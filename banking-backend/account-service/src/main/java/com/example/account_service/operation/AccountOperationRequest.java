package com.example.account_service.operation;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record AccountOperationRequest(
        @NotBlank String operationId,
        @NotBlank String transactionReference,
        @NotNull AccountOperationType operationType,
        @NotBlank String actorId,
        Long sourceAccountId,
        Long destinationAccountId,
        @NotNull @DecimalMin(value = "0.01") BigDecimal amount) { }
