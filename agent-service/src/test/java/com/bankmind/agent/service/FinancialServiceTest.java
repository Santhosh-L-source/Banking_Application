package com.bankmind.agent.service;

import com.bankmind.agent.dto.TransactionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FinancialServiceTest {

    private FinancialService financialService;

    @BeforeEach
    void setUp() {
        financialService = new FinancialService();
    }

    private TransactionResponse createTransaction(
            Long id,
            String amount,
            String type,
            String category,
            String status) {

        return new TransactionResponse(
                id,
                101L,
                new BigDecimal(amount),
                type,
                category,
                status,
                LocalDateTime.now()
        );
    }

    @Test
    void shouldCalculateCategoryExpenses() {

        List<TransactionResponse> transactions = List.of(
                createTransaction(
                        1L, "500", "DEBIT", "FOOD", "SUCCESS"),
                createTransaction(
                        2L, "1000", "DEBIT", "FOOD", "SUCCESS"),
                createTransaction(
                        3L, "2000", "DEBIT", "TRAVEL", "SUCCESS")
        );

        Map<String, BigDecimal> result =
                financialService.calculateExpenses(transactions);

        assertEquals(new BigDecimal("1500"), result.get("FOOD"));
        assertEquals(new BigDecimal("2000"), result.get("TRAVEL"));
    }

    @Test
    void shouldIgnoreCreditTransactions() {

        List<TransactionResponse> transactions = List.of(
                createTransaction(
                        1L, "5000", "CREDIT", "SALARY", "SUCCESS")
        );

        Map<String, BigDecimal> result =
                financialService.calculateExpenses(transactions);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldIgnoreFailedTransactions() {

        List<TransactionResponse> transactions = List.of(
                createTransaction(
                        1L, "1000", "DEBIT", "FOOD", "FAILED")
        );

        Map<String, BigDecimal> result =
                financialService.calculateExpenses(transactions);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldHandleMissingCategory() {

        List<TransactionResponse> transactions = List.of(
                createTransaction(
                        1L, "500", "DEBIT", null, "SUCCESS")
        );

        Map<String, BigDecimal> result =
                financialService.calculateExpenses(transactions);

        assertEquals(new BigDecimal("500"), result.get("OTHERS"));
    }
}