package com.example.account_service.dto;

import lombok.Data;

@Data
public class CreateAccountRequest
{
    private long userId;
    private String accountType;
}
