package com.example.transcation_service.idempotency;
import jakarta.persistence.*;
import lombok.Data;
import java.time.Instant;
@Entity @Data
@Table(name="idempotency_records", uniqueConstraints=@UniqueConstraint(name="uk_idempotency_scope", columnNames={"user_id","operation_type","request_key"}))
public class IdempotencyRecord {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="user_id",nullable=false) private Long userId;
 @Column(name="operation_type",nullable=false,length=16) private String operationType;
 @Column(name="request_key",nullable=false,length=128) private String requestKey;
 @Column(nullable=false,length=64) private String fingerprint;
 private Long transactionId;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private IdempotencyStatus status;
 private Integer httpStatus;
 @Column(nullable=false) private Instant createdAt;
 @Column(nullable=false) private Instant updatedAt;
}
