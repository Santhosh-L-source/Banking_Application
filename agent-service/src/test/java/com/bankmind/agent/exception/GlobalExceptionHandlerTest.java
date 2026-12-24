package com.bankmind.agent.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.client.RestClientException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {

        handler = new GlobalExceptionHandler();
    }

    @Test
    void shouldReturnForbiddenForUnauthorizedAccess() {

        ResponseEntity<Map<String, String>> response =
                handler.accessDenied(
                        new AccessDeniedException("Unauthorized")
                );

        assertEquals(
                HttpStatus.FORBIDDEN,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Access denied",
                response.getBody().get("error")
        );
    }

    @Test
    void shouldReturnBadGatewayForBackendFailure() {

        ResponseEntity<Map<String, String>> response =
                handler.backendError(
                        new RestClientException("Service unavailable")
                );

        assertEquals(
                HttpStatus.BAD_GATEWAY,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Banking service unavailable",
                response.getBody().get("error")
        );
    }

    @Test
    void shouldReturnInternalServerError() {

        ResponseEntity<Map<String, String>> response =
                handler.handleException(
                        new RuntimeException("Unexpected error")
                );

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                "Unable to process request",
                response.getBody().get("error")
        );
    }
}