package com.example.transcation_service.idempotency;
import com.example.transcation_service.entity.Transcation;
import com.example.transcation_service.repository.TranscationRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Instant;
import java.util.function.Supplier;
@Service
public class IdempotencyService {
 private final IdempotencyRepository records;
 private final TranscationRepository transactions;
 private final TransactionTemplate tx;
 public IdempotencyService(IdempotencyRepository records,TranscationRepository transactions,PlatformTransactionManager manager) {
  this.records=records; this.transactions=transactions;
  tx=new TransactionTemplate(manager); tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
 }
 public ResponseEntity<?> execute(Long user,String operation,String key,String fingerprint,Runnable authorize,Supplier<Transcation> effect) {
  // Re-authorize even completed requests before disclosing their result.
  authorize.run();
  IdempotencyRecord record;
  try {
   record=tx.execute(s -> {
    IdempotencyRecord r=new IdempotencyRecord(); r.setUserId(user); r.setOperationType(operation); r.setRequestKey(key);
    r.setFingerprint(fingerprint); r.setStatus(IdempotencyStatus.PROCESSING); r.setCreatedAt(Instant.now()); r.setUpdatedAt(r.getCreatedAt());
    return records.saveAndFlush(r);
   });
  } catch(DataIntegrityViolationException duplicate) {
   record=tx.execute(s -> records.findByUserIdAndOperationTypeAndRequestKey(user,operation,key).orElse(null));
   if(record==null) throw duplicate; // Do not misclassify other database failures as duplicates.
   if(!record.getFingerprint().equals(fingerprint)) throw new IdempotencyConflictException();
   return response(record);
  }
  // Reservation committed. No DB transaction is held across the remote effect.
  final Long id=record.getId();
  try {
   Transcation result=effect.get();
   tx.executeWithoutResult(s -> {
    IdempotencyRecord r=records.findById(id).orElseThrow(); r.setTransactionId(result.getId());
    r.setStatus(IdempotencyStatus.COMPLETED); r.setHttpStatus(201); r.setUpdatedAt(Instant.now()); records.saveAndFlush(r);
   });
   return ResponseEntity.status(201).body(result);
  } catch(RuntimeException uncertain) {
   // Even an apparent remote failure can follow an applied effect. Never automatically retry.
   try { tx.executeWithoutResult(s -> {
    IdempotencyRecord r=records.findById(id).orElseThrow(); r.setStatus(IdempotencyStatus.UNKNOWN); r.setHttpStatus(202);
    r.setUpdatedAt(Instant.now()); records.saveAndFlush(r);
   }); } catch(RuntimeException persistenceUnavailable) { /* Durable PROCESSING reservation still prevents replay. */ }
   return ResponseEntity.accepted().body(new IdempotencyResult(id,IdempotencyStatus.UNKNOWN,"Outcome uncertain; do not submit with a new key. Manual reconciliation is required."));
  }
 }
 private ResponseEntity<?> response(IdempotencyRecord r) {
  if(r.getStatus()==IdempotencyStatus.COMPLETED) {
   Transcation result=transactions.findById(r.getTransactionId()).orElseThrow(() -> new IllegalStateException("Stored result unavailable"));
   return ResponseEntity.status(r.getHttpStatus()).body(result);
  }
  return ResponseEntity.status(r.getHttpStatus()==null?202:r.getHttpStatus()).body(new IdempotencyResult(r.getId(),r.getStatus(),"Request already reserved; no additional operation was initiated."));
 }
}
