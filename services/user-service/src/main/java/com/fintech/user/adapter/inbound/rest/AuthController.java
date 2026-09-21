package com.fintech.user.adapter.inbound.rest;

import com.fintech.user.adapter.inbound.rest.dto.AuthResponse;
import com.fintech.user.adapter.inbound.rest.dto.CreateUserRequest;
import com.fintech.user.adapter.inbound.rest.dto.LoginRequest;
import com.fintech.user.adapter.inbound.rest.mapper.UserMapper;
import com.fintech.user.domain.model.User;
import com.fintech.user.domain.port.inbound.AuthServicePort;
import com.fintech.user.domain.port.inbound.UserServicePort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthServicePort authServicePort;
    private final UserServicePort userServicePort;
    private final UserMapper userMapper;

    @PostMapping("/register")
    public ResponseEntity<com.fintech.user.adapter.inbound.rest.dto.UserResponse> register(
            @Valid @RequestBody CreateUserRequest request) {
        User user = userMapper.toEntity(request);
        User createdUser = userServicePort.createUser(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(userMapper.toResponse(createdUser));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authServicePort.authenticate(request.getEmail(), request.getPassword());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@RequestParam String refreshToken) {
        AuthResponse response = authServicePort.refreshToken(refreshToken);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String token) {
        authServicePort.logout(token);
        return ResponseEntity.noContent().build();
    }
}
