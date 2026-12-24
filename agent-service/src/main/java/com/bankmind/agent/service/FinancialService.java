package com.bankmind.agent.service;

import com.bankmind.agent.dto.TransactionResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class FinancialService {

    public Map<String, BigDecimal> calculateExpenses(
            List<TransactionResponse> transactions) {

        Map<String, BigDecimal> expenses = new HashMap<>();

        for (TransactionResponse transaction : transactions) {

            if (!"DEBIT".equalsIgnoreCase(
                    transaction.transactionType())) {

                continue;
            }

            if (!"SUCCESS".equalsIgnoreCase(
                    transaction.status())) {

                continue;
            }

            if (transaction.amount() == null) {
                continue;
            }

            String category = transaction.category();

            if (category == null || category.isBlank()) {
                category = "OTHERS";
            }

            expenses.merge(
                    category,
                    transaction.amount(),
                    BigDecimal::add
            );
        }

        return expenses;
    }
}