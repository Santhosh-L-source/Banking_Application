package com.bankmind.agent.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class SecurityConfigTest {

    private final byte[] secret =
            "12345678901234567890123456789012"
                    .getBytes(StandardCharsets.UTF_8);

    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {

        SecurityConfig config = new SecurityConfig();

        jwtDecoder = config.jwtDecoder(
                Base64.getEncoder().encodeToString(secret)
        );
    }

    private String createToken(
            byte[] signingKey,
            Instant expiration) throws Exception {

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject("student@example.com")
                .claim("userId", 101L)
                .issueTime(Date.from(
                        Instant.now().minusSeconds(3600)))
                .expirationTime(Date.from(expiration))
                .build();

        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claims
        );

        signedJWT.sign(new MACSigner(signingKey));

        return signedJWT.serialize();
    }

    @Test
    void shouldDecodeValidToken() throws Exception {

        String token = createToken(
                secret,
                Instant.now().plusSeconds(3600)
        );

        Jwt jwt = jwtDecoder.decode(token);

        assertNotNull(jwt);

        assertEquals(
                "student@example.com",
                jwt.getSubject()
        );

        assertEquals(
                101L,
                ((Number) jwt.getClaim("userId")).longValue()
        );
    }

    @Test
    void shouldRejectInvalidSignature() throws Exception {

        byte[] wrongSecret =
                "abcdefghijklmnopqrstuvwxyz123456"
                        .getBytes(StandardCharsets.UTF_8);

        String token = createToken(
                wrongSecret,
                Instant.now().plusSeconds(3600)
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }

    @Test
    void shouldRejectExpiredToken() throws Exception {

        String token = createToken(
                secret,
                Instant.now().minusSeconds(600)
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(token)
        );
    }
}