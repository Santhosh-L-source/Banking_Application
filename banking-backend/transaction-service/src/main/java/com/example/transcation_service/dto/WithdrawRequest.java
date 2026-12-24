package com.example.transcation_service.dto;

import lombok.Data;

@Data
public class WithdrawRequest {
    private Long accountId;
    private Double amount;
}

