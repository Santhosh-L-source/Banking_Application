package com.example.account_service.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
@Table(name="accounts")
public class Account
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long userId;
    @Column(nullable = false)
    private String accountNumber;
    @Column(nullable = false)
    private String accountType;
    @Column(nullable = false, precision = 19, scale = 2)
    private java.math.BigDecimal balance;
    @Column(nullable = false)
    private String status;
    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Version
    private Long version;
}
