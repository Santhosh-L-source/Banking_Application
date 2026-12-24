package com.bankmind.agent.tools;

import com.bankmind.agent.client.AccountClient;
import com.bankmind.agent.dto.AccountResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountToolsTest {

    @Mock
    private AccountClient accountClient;

    @Test
    void shouldRetrieveAccountDetails() {

        // Arrange
        AccountResponse mockResponse = new AccountResponse(
                1L,
                101L,
                "1234567890",
                "SAVINGS",
                new BigDecimal("25000"),
                "ACTIVE"
        );

        when(accountClient.getAccount(1L, "test-token"))
                .thenReturn(mockResponse);

        AccountTools accountTools = new AccountTools(
                accountClient,
                1L,
                "test-token"
        );

        // Act
        AccountResponse result = accountTools.getAccountDetails();

        // Assert
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(101L, result.userId());
        assertEquals("1234567890", result.accountNumber());
        assertEquals("SAVINGS", result.accountType());
        assertEquals(new BigDecimal("25000"), result.balance());
        assertEquals("ACTIVE", result.status());

        verify(accountClient, times(1))
                .getAccount(1L, "test-token");
    }

    @Test
    void shouldHandleZeroBalance() {

        AccountResponse mockResponse = new AccountResponse(
                1L,
                101L,
                "1234567890",
                "SAVINGS",
                BigDecimal.ZERO,
                "ACTIVE"
        );

        when(accountClient.getAccount(1L, "test-token"))
                .thenReturn(mockResponse);

        AccountTools accountTools = new AccountTools(
                accountClient,
                1L,
                "test-token"
        );

        AccountResponse result = accountTools.getAccountDetails();

        assertNotNull(result);
        assertEquals(BigDecimal.ZERO, result.balance());

        verify(accountClient, times(1))
                .getAccount(1L, "test-token");
    }

    @Test
    void shouldHandleInactiveAccount() {

        AccountResponse mockResponse = new AccountResponse(
                1L,
                101L,
                "1234567890",
                "SAVINGS",
                new BigDecimal("5000"),
                "INACTIVE"
        );

        when(accountClient.getAccount(1L, "test-token"))
                .thenReturn(mockResponse);

        AccountTools accountTools = new AccountTools(
                accountClient,
                1L,
                "test-token"
        );

        AccountResponse result = accountTools.getAccountDetails();

        assertNotNull(result);
        assertEquals("INACTIVE", result.status());
    }

    @Test
    void shouldHandleAccountNotFound() {

        when(accountClient.getAccount(99L, "test-token"))
                .thenThrow(new RestClientException("Account not found"));

        AccountTools accountTools = new AccountTools(
                accountClient,
                99L,
                "test-token"
        );

        assertThrows(
                RestClientException.class,
                accountTools::getAccountDetails
        );

        verify(accountClient, times(1))
                .getAccount(99L, "test-token");
    }

    @Test
    void shouldHandleAccountServiceUnavailable() {

        when(accountClient.getAccount(1L, "test-token"))
                .thenThrow(
                        new RestClientException("Service unavailable")
                );

        AccountTools accountTools = new AccountTools(
                accountClient,
                1L,
                "test-token"
        );

        assertThrows(
                RestClientException.class,
                accountTools::getAccountDetails
        );
    }
}