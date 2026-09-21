package com.fintech.user.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider provider;

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider();
        ReflectionTestUtils.setField(provider, "jwtSecret",
                "this-is-a-very-secure-and-long-secret-key-for-jwt-signing-256-bits-minimum");
        ReflectionTestUtils.setField(provider, "jwtExpiration", 60_000L);
        ReflectionTestUtils.setField(provider, "refreshExpiration", 120_000L);
    }

    @Test
    void accessTokenUsesUserIdAsSubjectAndCarriesGatewayClaims() {
        String token = provider.generateToken("8d68d16b-9dfa-4a7a-8878-b383f856a222",
                "user@example.com", Set.of("ROLE_USER", "ROLE_MANAGER"));

        assertThat(provider.validateToken(token)).isTrue();
        assertThat(provider.getEmailFromToken(token)).isEqualTo("user@example.com");
        assertThat(provider.getUserIdFromToken(token)).isEqualTo("8d68d16b-9dfa-4a7a-8878-b383f856a222");
        assertThat(provider.getRolesFromToken(token)).containsExactlyInAnyOrder("ROLE_USER", "ROLE_MANAGER");
        assertThat(provider.isRefreshToken(token)).isFalse();
        assertThat(provider.getRemainingExpiration(token)).isPositive();
    }

    @Test
    void refreshTokenCarriesEmailAndIsValid() {
        String token = provider.generateRefreshToken("8d68d16b-9dfa-4a7a-8878-b383f856a222", "user@example.com");

        assertThat(provider.validateToken(token)).isTrue();
        assertThat(provider.getEmailFromToken(token)).isEqualTo("user@example.com");
        assertThat(provider.isRefreshToken(token)).isTrue();
    }
}
