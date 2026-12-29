package com.example.transcation_service.idempotency;
public record IdempotencyResult(Long requestId, IdempotencyStatus status, String message) {}
