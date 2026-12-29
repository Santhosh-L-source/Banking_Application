package com.example.transcation_service.idempotency;
import com.example.transcation_service.dto.*;
import com.example.transcation_service.services.TranscationService;
import com.example.transcation_service.security.AccountAuthorization;
import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.ResponseEntity;
@Service
public class TransactionRequests {
 private final IdempotencyService idempotency; private final RequestFingerprintService fingerprints;
 private final AccountAuthorization auth; private final TranscationService service;
 public TransactionRequests(IdempotencyService i,RequestFingerprintService f,AccountAuthorization a,TranscationService s) { idempotency=i; fingerprints=f; auth=a; service=s; }
 public ResponseEntity<?> deposit(String key,Jwt jwt,DepositRequest r) {
  fingerprints.validateKey(key);
  String fp=fingerprints.fingerprint("DEPOSIT",null,r.getAccountId(),r.getAmount());
  return idempotency.execute(auth.user(jwt),"DEPOSIT",key,fp,()->auth.financialOwner(r.getAccountId(),jwt),()->service.deposit(r));
 }
 public ResponseEntity<?> withdraw(String key,Jwt jwt,WithdrawRequest r) {
  fingerprints.validateKey(key);
  String fp=fingerprints.fingerprint("WITHDRAW",r.getAccountId(),null,r.getAmount());
  return idempotency.execute(auth.user(jwt),"WITHDRAW",key,fp,()->auth.financialOwner(r.getAccountId(),jwt),()->service.withdraw(r));
 }
 public ResponseEntity<?> transfer(String key,Jwt jwt,TransferRequest r) {
  fingerprints.validateKey(key);
  fingerprints.fingerprint("TRANSFER",r.getFromAccountId(),r.getToAccountId(),r.getAmount());
  auth.financialOwner(r.getFromAccountId(),jwt);
  Long destination=auth.destination(r.getToAccountId(),r.getToAccountNumber(),jwt);
  if(destination.equals(r.getFromAccountId())) throw new IllegalArgumentException("Source and destination must differ");
  r.setToAccountId(destination); r.setToAccountNumber(null);
  String fp=fingerprints.fingerprint("TRANSFER",r.getFromAccountId(),destination,r.getAmount());
  return idempotency.execute(auth.user(jwt),"TRANSFER",key,fp,()->auth.financialOwner(r.getFromAccountId(),jwt),()->service.transfer(r));
 }
}
