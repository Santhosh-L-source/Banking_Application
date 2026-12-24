package com.bankmind.agent.service;

import com.bankmind.agent.dto.AccountResponse;
import com.bankmind.agent.dto.RetrievalResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WithdrawalAssessmentServiceTest {
    private final WithdrawalAssessmentService service = new WithdrawalAssessmentService();

    @Test void calculatesHybridWithdrawalWithoutExecutingIt() {
        var account = new AccountResponse(1L, 7L, "masked", "SAVINGS", new BigDecimal("12000"), "ACTIVE");
        var policy = new RetrievalResponse.Evidence(UUID.randomUUID(), "minimum-balance-policy.md", "ACCOUNT", "c1", null,
                "Savings Account", "Minimum balance is INR 5,000.", .9, "1.0", "minimum-balance-policy.md#c1", "2026-01-01");

        String result = service.assess("Can I withdraw ₹10,000 without violating the policy?", account, List.of(policy)).orElseThrow();

        assertTrue(result.contains("Remaining balance: ₹2,000"));
        assertTrue(result.contains("Minimum required balance: ₹5,000"));
        assertTrue(result.contains("would fall below"));
        assertTrue(result.contains("not executed"));
        assertTrue(result.contains("minimum-balance-policy.md"));
    }

    @Test void returnsNoAssessmentWithoutEvidence() {
        assertTrue(service.assess("withdraw ₹10,000", new AccountResponse(1L, 7L, "masked", "SAVINGS", new BigDecimal("12000"), "ACTIVE"), List.of()).isEmpty());
    }
}
