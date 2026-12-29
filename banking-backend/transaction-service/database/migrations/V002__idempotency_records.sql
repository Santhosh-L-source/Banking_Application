-- Manual migration: run only against an explicitly selected database after backup/review.
CREATE TABLE idempotency_records (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT NOT NULL,
 operation_type VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 request_key VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 fingerprint VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 transaction_id BIGINT NULL,
 status VARCHAR(16) NOT NULL,
 http_status INT NULL,
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL,
 CONSTRAINT uk_idempotency_scope UNIQUE (user_id,operation_type,request_key),
 CONSTRAINT fk_idempotency_transaction FOREIGN KEY (transaction_id) REFERENCES transcations(id),
 INDEX ix_idempotency_status_updated (status,updated_at)
) ENGINE=InnoDB;
