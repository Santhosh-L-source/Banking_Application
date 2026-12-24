package com.bankmind.agent.service;

import com.bankmind.agent.dto.TransactionResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class FraudService {

    private static final BigDecimal HIGH_AMOUNT =
            new BigDecimal("50000");

    public List<String> analyze(
            List<TransactionResponse> transactions) {

        List<String> warnings = new ArrayList<>();

        for (TransactionResponse transaction : transactions) {

            if (transaction.amount() != null
                    && transaction.amount()
                    .compareTo(HIGH_AMOUNT) > 0) {

                warnings.add(
                        "High-value transaction detected: "
                                + transaction.id()
                                + ", Amount: "
                                + transaction.amount()
                );
            }
        }

        long failedCount = transactions.stream()
                .filter(t -> "FAILED".equalsIgnoreCase(t.status()))
                .count();

        if (failedCount >= 3) {

            warnings.add("Multiple failed transactions detected.");
        }

        if (warnings.isEmpty()) {

            warnings.add(
                    "No risk indicators detected by the current rules."
            );
        }

        return warnings;
    }
}