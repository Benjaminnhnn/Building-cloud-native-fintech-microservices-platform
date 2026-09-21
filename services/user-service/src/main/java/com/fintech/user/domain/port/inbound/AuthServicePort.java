package com.fintech.user.domain.port.inbound;

import com.fintech.user.adapter.inbound.rest.dto.AuthResponse;

public interface AuthServicePort {
    AuthResponse authenticate(String email, String password);
    AuthResponse refreshToken(String refreshToken);
    boolean validateToken(String token);
    void logout(String token);
}
