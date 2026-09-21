package com.fintech.user.domain.service;

import com.fintech.user.adapter.inbound.rest.dto.AuthResponse;
import com.fintech.user.domain.model.User;
import com.fintech.user.domain.model.UserStatus;
import com.fintech.user.domain.port.inbound.AuthServicePort;
import com.fintech.user.domain.port.outbound.UserRepositoryPort;
import com.fintech.user.config.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthServicePort {

    private final UserRepositoryPort userRepositoryPort;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate redisTemplate;

    @Override
    public AuthResponse authenticate(String email, String password) {
        User user = userRepositoryPort.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
                
        if (user.getStatus() != UserStatus.ACTIVE || !passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        
        Set<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());
        String userId = user.getId().toString();
        String accessToken = jwtTokenProvider.generateToken(userId, user.getEmail(), roles);
        String refreshToken = jwtTokenProvider.generateRefreshToken(userId, user.getEmail());
        
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getExpiration())
                .build();
    }

    @Override
    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtTokenProvider.validateToken(refreshToken)
                || !jwtTokenProvider.isRefreshToken(refreshToken)
                || Boolean.TRUE.equals(redisTemplate.hasKey("blacklist:" + refreshToken))) {
            throw new IllegalArgumentException("Invalid refresh token");
        }
        
        String email = jwtTokenProvider.getEmailFromToken(refreshToken);
        User user = userRepositoryPort.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException("User is not active");
        }
        Set<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());
        String newAccessToken = jwtTokenProvider.generateToken(user.getId().toString(), email, roles);
        
        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getExpiration())
                .build();
    }

    @Override
    public boolean validateToken(String token) {
        if (Boolean.TRUE.equals(redisTemplate.hasKey("blacklist:" + token))) {
            return false;
        }
        return jwtTokenProvider.validateToken(token);
    }

    @Override
    public void logout(String token) {
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (token != null && jwtTokenProvider.validateToken(token)) {
            long expiration = jwtTokenProvider.getRemainingExpiration(token);
            if (expiration > 0) {
                redisTemplate.opsForValue().set("blacklist:" + token, "logout", Duration.ofMillis(expiration));
            }
        }
    }
}
