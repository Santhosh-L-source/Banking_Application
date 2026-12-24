package com.bankmind.agent.service;

import com.bankmind.agent.dto.TransactionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FraudServiceTest {

    private FraudService fraudService;

    @BeforeEach
    void setUp() {
        fraudService = new FraudService();
    }

    @Test
    void shouldDetectHighValueTransaction() {

        // Arrange
        TransactionResponse transaction =
                new TransactionResponse(
                        1L,
                        101L,
                        new BigDecimal("75000"),
                        "DEBIT",
                        "SHOPPING",
                        "SUCCESS",
                        LocalDateTime.now()
                );

        // Act
        List<String> result =
                fraudService.analyze(List.of(transaction));

        // Assert
        assertTrue(result.get(0)
                .contains("High-value transaction detected"));
    }

    @Test
    void shouldNotFlagNormalTransaction() {

        TransactionResponse transaction =
                new TransactionResponse(
                        2L,
                        101L,
                        new BigDecimal("500"),
                        "DEBIT",
                        "FOOD",
                        "SUCCESS",
                        LocalDateTime.now()
                );

        List<String> result =
                fraudService.analyze(List.of(transaction));

        assertEquals(
                "No risk indicators detected by the current rules.",
                result.get(0)
        );
    }

    @Test
    void shouldDetectMultipleFailedTransactions() {

        TransactionResponse transaction =
                new TransactionResponse(
                        3L,
                        101L,
                        new BigDecimal("1000"),
                        "DEBIT",
                        "OTHERS",
                        "FAILED",
                        LocalDateTime.now()
                );

        List<String> result = fraudService.analyze(
                List.of(transaction, transaction, transaction)
        );

        assertTrue(result.contains(
                "Multiple failed transactions detected."
        ));
    }

    @Test
    void shouldHandleEmptyTransactions() {

        List<String> result =
                fraudService.analyze(List.of());

        assertEquals(
                "No risk indicators detected by the current rules.",
                result.get(0)
        );
    }
}