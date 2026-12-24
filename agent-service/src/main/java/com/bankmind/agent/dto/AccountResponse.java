package com.bankmind.agent.dto;

import java.math.BigDecimal;

public record AccountResponse(
    Long id,
    Long userId,
    String accountNumber,
    String accountType,
    BigDecimal balance,
    String status
) {}
