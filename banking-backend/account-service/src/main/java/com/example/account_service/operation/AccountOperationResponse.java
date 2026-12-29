package com.example.account_service.operation;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountOperationResponse(String operationId, String transactionReference,
        AccountOperationType operationType, AccountOperationStatus status,
        BigDecimal amount, Long sourceAccountId, Long destinationAccountId,
        String resultSnapshot, Instant createdAt, Instant completedAt) {
    public static AccountOperationResponse from(AccountOperation o) {
        return new AccountOperationResponse(o.getOperationId(), o.getTransactionReference(), o.getOperationType(),
                o.getStatus(), o.getAmount(), o.getSourceAccountId(), o.getDestinationAccountId(),
                o.getResultSnapshot(), o.getCreatedAt(), o.getCompletedAt());
    }
}
