package com.example.transcation_service.controllers;

import com.example.transcation_service.dto.DepositRequest;
import com.example.transcation_service.dto.TransferRequest;
import com.example.transcation_service.dto.WithdrawRequest;
import com.example.transcation_service.entity.Transcation;
import com.example.transcation_service.services.TranscationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/transcations", "/transactions"})
public class TranscationController {

    @Autowired
    private TranscationService transcationService;

    @Autowired private com.example.transcation_service.idempotency.TransactionRequests requests;
    @Autowired private com.example.transcation_service.security.AccountAuthorization authorization;

    @PostMapping("/deposit")
    public ResponseEntity<?> deposit(@RequestHeader("Idempotency-Key") String key,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt,
            @RequestBody DepositRequest request) {
        return requests.deposit(key,jwt,request);
    }

    @PostMapping("/withdraw")
    public ResponseEntity<?> withdraw(@RequestHeader("Idempotency-Key") String key,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt,
            @RequestBody WithdrawRequest request) {
        return requests.withdraw(key,jwt,request);
    }

    @PostMapping("/transfer")
    public ResponseEntity<?> transfer(@RequestHeader("Idempotency-Key") String key,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt,
            @RequestBody TransferRequest request) {
        return requests.transfer(key,jwt,request);
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<Transcation>> getAccountTranscations(@PathVariable Long accountId, @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt) {
        authorization.owner(accountId,jwt);
        List<Transcation> transcationList = transcationService.getAccountTranscations(accountId);
        return ResponseEntity.ok(transcationList);
    }

    @GetMapping("/{transcationId}")
    public ResponseEntity<Transcation> getTranscations(@PathVariable Long transcationId, @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt) {
        Transcation transcation = transcationService.getTranscations(transcationId);
        authorization.owner(transcation.getFromAccountId()!=null?transcation.getFromAccountId():transcation.getToAccountId(),jwt);
        return ResponseEntity.ok(transcation);
    }

    @GetMapping("/account/{accountId}/estatement")
    public ResponseEntity<String> issueEStatement(@PathVariable Long accountId, @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.oauth2.jwt.Jwt jwt) {
        authorization.owner(accountId,jwt);
        String statement = transcationService.generateEStatement(accountId);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=estatement-account-" + accountId + ".txt")
                .body(statement);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleBusinessException(RuntimeException ex) {
        if(ex instanceof org.springframework.security.access.AccessDeniedException) return ResponseEntity.status(403).body("Access denied");
        if(ex instanceof com.example.transcation_service.idempotency.IdempotencyConflictException) return ResponseEntity.status(409).body("Idempotency key conflicts with an earlier request");
        if(ex instanceof IllegalArgumentException || ex instanceof ArithmeticException) return ResponseEntity.badRequest().body("Invalid transaction request");
        return ResponseEntity.status(503).body("Transaction service unavailable; retry only with the same idempotency key");
    }
}

