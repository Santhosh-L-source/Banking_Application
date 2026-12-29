package com.example.account_service.operation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountOperationRepository extends JpaRepository<AccountOperation, Long> {
    Optional<AccountOperation> findByOperationId(String operationId);
}
