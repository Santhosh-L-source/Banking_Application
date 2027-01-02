package com.bankmind.gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import java.net.InetSocketAddress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimiterConfigTest {

    private final RateLimiterConfig config = new RateLimiterConfig();

    @Test
    void resolvesDistinctHashedKeysPerBearerToken() {
        String token1 = "jwt-token-user-one";
        String token2 = "jwt-token-user-two";

        var exchange1 = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/agent/chat")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .remoteAddress(new InetSocketAddress("10.0.0.5", 12345))
        );
        var exchange2 = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/agent/chat")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token2)
                        .remoteAddress(new InetSocketAddress("10.0.0.5", 12346))
        );

        String key1 = config.userOrIpKeyResolver().resolve(exchange1).block();
        String key2 = config.userOrIpKeyResolver().resolve(exchange2).block();

        assertNotNull(key1);
        assertNotNull(key2);
        assertTrue(key1.startsWith("user:"));
        assertTrue(key2.startsWith("user:"));
        assertFalse(key1.contains(token1));
        assertFalse(key2.contains(token2));
        assertNotEquals(key1, key2);
    }

    @Test
    void fallsBackToRemoteIpWhenBearerTokenIsBlank() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/accounts/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer   ")
                        .remoteAddress(new InetSocketAddress("192.168.1.50", 40001))
        );

        String key = config.userOrIpKeyResolver().resolve(exchange).block();
        assertEquals("ip:192.168.1.50", key);
    }

    @Test
    void ignoresForwardedHeaderAndUsesRemoteAddressWhenUnauthenticated() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/login")
                        .header("X-Forwarded-For", "203.0.113.10, 10.0.0.1")
                        .remoteAddress(new InetSocketAddress("10.0.0.1", 54321))
        );

        String key = config.userOrIpKeyResolver().resolve(exchange).block();
        assertEquals("ip:10.0.0.1", key);
    }

    @Test
    void fallsBackToUnknownWhenRemoteAddressIsMissing() {
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/me")
        );

        String key = config.userOrIpKeyResolver().resolve(exchange).block();
        assertEquals("ip:unknown", key);
    }
}
