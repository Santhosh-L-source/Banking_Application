package com.example.account_service.operation;

public class OperationConflictException extends RuntimeException {
    public OperationConflictException() { super("Operation ID conflicts with a different request"); }
}
