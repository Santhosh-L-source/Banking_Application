package com.example.account_service.operation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Entity
@Table(name = "account_operations",
        uniqueConstraints = @UniqueConstraint(name = "uk_account_operations_operation_id", columnNames = "operation_id"),
        indexes = {
                @Index(name = "ix_account_operations_transaction_reference", columnList = "transaction_reference"),
                @Index(name = "ix_account_operations_status", columnList = "status"),
                @Index(name = "ix_account_operations_created_at", columnList = "created_at")
        })
public class AccountOperation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "operation_id", nullable = false, length = 128)
    private String operationId;

    @Column(name = "transaction_reference", nullable = false, length = 128)
    private String transactionReference;

    @Enumerated(EnumType.STRING)
    @Column(name = "operation_type", nullable = false, length = 16)
    private AccountOperationType operationType;

    @Column(name = "actor_id", nullable = false, length = 128)
    private String actorId;

    @Column(name = "source_account_id")
    private Long sourceAccountId;

    @Column(name = "destination_account_id")
    private Long destinationAccountId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "request_fingerprint", nullable = false, length = 64)
    private String requestFingerprint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AccountOperationStatus status;

    @Column(name = "result_snapshot", columnDefinition = "TEXT")
    private String resultSnapshot;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;
}
