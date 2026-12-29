package com.example.transcation_service.dto;

import lombok.Data;

@Data
public class TransferRequest {
    private Long fromAccountId;
    private Long toAccountId;
    private String toAccountNumber;
    private java.math.BigDecimal amount;
}

