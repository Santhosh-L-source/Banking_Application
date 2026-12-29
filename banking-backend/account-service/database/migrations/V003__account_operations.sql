-- Manual migration. Apply only to the intended Account Service database after backup and review.
CREATE TABLE account_operations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    operation_id VARCHAR(128) NOT NULL,
    transaction_reference VARCHAR(128) NOT NULL,
    operation_type VARCHAR(16) NOT NULL,
    actor_id VARCHAR(128) NOT NULL,
    source_account_id BIGINT NULL,
    destination_account_id BIGINT NULL,
    amount DECIMAL(19,2) NOT NULL,
    request_fingerprint CHAR(64) NOT NULL,
    status VARCHAR(16) NOT NULL,
    result_snapshot TEXT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    completed_at TIMESTAMP(6) NULL,
    CONSTRAINT pk_account_operations PRIMARY KEY (id),
    CONSTRAINT uk_account_operations_operation_id UNIQUE (operation_id),
    INDEX ix_account_operations_transaction_reference (transaction_reference),
    INDEX ix_account_operations_status (status),
    INDEX ix_account_operations_created_at (created_at)
) ENGINE=InnoDB;
