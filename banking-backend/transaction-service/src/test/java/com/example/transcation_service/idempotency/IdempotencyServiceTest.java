package com.example.transcation_service.idempotency;
import com.example.transcation_service.repository.TranscationRepository;
import com.example.transcation_service.entity.Transcation;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import java.util.Optional;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class IdempotencyServiceTest {
 private final IdempotencyRepository repository=mock(IdempotencyRepository.class);
 private final TranscationRepository transactions=mock(TranscationRepository.class);
 private final PlatformTransactionManager manager=mock(PlatformTransactionManager.class);
 private IdempotencyService service() {
  when(manager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
  return new IdempotencyService(repository,transactions,manager);
 }
 private IdempotencyRecord record(IdempotencyStatus status) {
  IdempotencyRecord r=new IdempotencyRecord(); r.setId(1L); r.setFingerprint("fp"); r.setStatus(status); r.setTransactionId(2L); r.setHttpStatus(201); return r;
 }
 @Test void newRequestCommitsReservationThenPersistsResult() {
  IdempotencyRecord r=record(IdempotencyStatus.PROCESSING);
  when(repository.saveAndFlush(any())).thenAnswer(a -> { IdempotencyRecord x=a.getArgument(0); x.setId(1L); return x; });
  when(repository.findById(1L)).thenReturn(Optional.of(r));
  Transcation result=new Transcation(); result.setId(2L);
  var response=service().execute(5L,"DEPOSIT","key","fp",()->{},()->{ verify(manager).commit(any()); return result; });
  assertEquals(201,response.getStatusCode().value()); assertEquals(IdempotencyStatus.COMPLETED,r.getStatus());
 }
 @Test void completedDuplicateDoesNotExecuteAndConflictIsRejected() {
  doThrow(new DataIntegrityViolationException("duplicate")).when(repository).saveAndFlush(any());
  when(repository.findByUserIdAndOperationTypeAndRequestKey(5L,"DEPOSIT","key")).thenReturn(Optional.of(record(IdempotencyStatus.COMPLETED)));
  when(transactions.findById(2L)).thenReturn(Optional.of(new Transcation()));
  Supplier<Transcation> effect=mock(Supplier.class);
  var service=service(); assertEquals(201,service.execute(5L,"DEPOSIT","key","fp",()->{},effect).getStatusCode().value());
  assertThrows(IdempotencyConflictException.class,()->service.execute(5L,"DEPOSIT","key","different",()->{},effect)); verifyNoInteractions(effect);
 }
 @Test void timeoutIsUnknownAndNotRetried() {
  IdempotencyRecord r=record(IdempotencyStatus.PROCESSING);
  when(repository.saveAndFlush(any())).thenReturn(r); when(repository.findById(1L)).thenReturn(Optional.of(r));
  var response=service().execute(5L,"DEPOSIT","key","fp",()->{},()->{throw new org.springframework.web.client.ResourceAccessException("timeout");});
  assertEquals(202,response.getStatusCode().value()); assertEquals(IdempotencyStatus.UNKNOWN,r.getStatus());
 }
 @Test void processingAndUnknownDuplicatesNeverExecute() {
  for(var status:new IdempotencyStatus[]{IdempotencyStatus.PROCESSING,IdempotencyStatus.UNKNOWN}) {
   var r=record(status); r.setHttpStatus(202);
   doThrow(new DataIntegrityViolationException("duplicate")).when(repository).saveAndFlush(any());
   when(repository.findByUserIdAndOperationTypeAndRequestKey(5L,"DEPOSIT","key")).thenReturn(Optional.of(r));
   Supplier<Transcation> effect=mock(Supplier.class);
   assertEquals(202,service().execute(5L,"DEPOSIT","key","fp",()->{},effect).getStatusCode().value()); verifyNoInteractions(effect);
  }
 }
 @Test void authorizationRunsBeforeLookingUpStoredResponses() {
  assertThrows(AccessDeniedException.class,()->service().execute(6L,"DEPOSIT","key","fp",()->{throw new AccessDeniedException("denied");},()->null));
  verifyNoInteractions(repository,transactions);
 }
}
