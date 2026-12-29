package com.example.transcation_service.idempotency;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface IdempotencyRepository extends JpaRepository<IdempotencyRecord,Long> {
 Optional<IdempotencyRecord> findByUserIdAndOperationTypeAndRequestKey(Long userId,String operationType,String requestKey);
}
