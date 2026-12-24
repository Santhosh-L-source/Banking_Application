package com.bankmind.agent.tools;

import com.bankmind.agent.client.TransactionClient;
import com.bankmind.agent.dto.TransactionResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionToolsTest {

    @Mock
    private TransactionClient transactionClient;

    @Test
    void shouldRetrieveTransactions() {

        TransactionResponse transaction =
                new TransactionResponse(
                        1L,
                        101L,
                        new BigDecimal("1000"),
                        "DEBIT",
                        "FOOD",
                        "SUCCESS",
                        LocalDateTime.now()
                );

        when(transactionClient.getTransactions(
                101L, "test-token"))
                .thenReturn(List.of(transaction));

        TransactionTools tools = new TransactionTools(
                transactionClient,
                101L,
                "test-token"
        );

        List<TransactionResponse> result =
                tools.getTransactions();

        assertEquals(1, result.size());

        assertEquals(
                new BigDecimal("1000"),
                result.get(0).amount()
        );

        verify(transactionClient, times(1))
                .getTransactions(101L, "test-token");
    }

    @Test
    void shouldReturnEmptyTransactionHistory() {

        when(transactionClient.getTransactions(
                101L, "test-token"))
                .thenReturn(List.of());

        TransactionTools tools = new TransactionTools(
                transactionClient,
                101L,
                "test-token"
        );

        assertTrue(tools.getTransactions().isEmpty());
    }
}