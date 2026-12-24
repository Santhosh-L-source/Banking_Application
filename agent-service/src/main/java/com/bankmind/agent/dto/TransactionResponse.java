package com.bankmind.agent.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(
    Long id,
    @JsonAlias({"fromAccountId", "toAccountId"})
    Long accountId,
    BigDecimal amount,
    @JsonAlias("type")
    String transactionType,
    String category,
    String status,
    LocalDateTime createdAt
) {}
