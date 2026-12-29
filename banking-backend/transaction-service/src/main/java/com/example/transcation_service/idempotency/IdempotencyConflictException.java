package com.example.transcation_service.idempotency;
public class IdempotencyConflictException extends RuntimeException {
 public IdempotencyConflictException() { super("Idempotency key was already used for another request"); }
}
