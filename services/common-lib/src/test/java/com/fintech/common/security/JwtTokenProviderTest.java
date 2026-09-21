package com.fintech.common.security;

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
        provider.init();
    }

    @Test
    void generatedTokenContainsIdentityAndRoles() {
        String token = provider.generateToken("user-123", "user@example.com", Set.of("ROLE_USER"));

        assertThat(provider.validateToken(token)).isTrue();
        assertThat(provider.getUserIdFromToken(token)).isEqualTo("user-123");
        assertThat(provider.getClaimsFromToken(token).get("email", String.class)).isEqualTo("user@example.com");
        assertThat(provider.getClaimsFromToken(token).get("roles", java.util.Collection.class)).contains("ROLE_USER");
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtTokenProvider anotherProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(anotherProvider, "jwtSecret",
                "another-very-secure-and-long-secret-key-for-jwt-signing-256-bits-minimum");
        ReflectionTestUtils.setField(anotherProvider, "jwtExpiration", 60_000L);
        anotherProvider.init();

        String foreignToken = anotherProvider.generateToken("user-123", "user@example.com", Set.of("ROLE_USER"));
        assertThat(provider.validateToken(foreignToken)).isFalse();
    }
}
