package com.example.transcation_service.dto;

import lombok.Data;

@Data
public class DepositRequest {
    private Long accountId;
    private java.math.BigDecimal amount;
}

