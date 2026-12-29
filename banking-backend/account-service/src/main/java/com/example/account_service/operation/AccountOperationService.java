package com.example.account_service.operation;

import com.example.account_service.entity.Account;
import com.example.account_service.repository.AccountRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Service
public class AccountOperationService {
    private final AccountOperationRepository operations;
    private final AccountRepository accounts;
    private final OperationFingerprintService fingerprints;
    public AccountOperationService(AccountOperationRepository operations, AccountRepository accounts, OperationFingerprintService fingerprints) {
        this.operations = operations; this.accounts = accounts; this.fingerprints = fingerprints;
    }
    @Transactional
    public AccountOperationResponse execute(AccountOperationRequest request) {
        validate(request);
        String fingerprint = fingerprints.fingerprint(request);
        var prior = operations.findByOperationId(request.operationId());
        if (prior.isPresent()) return replay(prior.get(), fingerprint);
        AccountOperation op = new AccountOperation();
        op.setOperationId(request.operationId()); op.setTransactionReference(request.transactionReference());
        op.setOperationType(request.operationType()); op.setActorId(request.actorId());
        op.setSourceAccountId(request.sourceAccountId()); op.setDestinationAccountId(request.destinationAccountId());
        op.setAmount(request.amount().setScale(2)); op.setRequestFingerprint(fingerprint);
        op.setCreatedAt(Instant.now());
        // Insert reservation inside the same transaction; duplicate-key aborts and rolls back all effects.
        try { operations.saveAndFlush(op); }
        catch (DataIntegrityViolationException duplicate) { throw new OperationConflictException(); }
        switch (request.operationType()) {
            case DEPOSIT -> { Account to = lock(request.destinationAccountId()); active(to); to.setBalance(to.getBalance().add(op.getAmount())); }
            case WITHDRAWAL -> { Account from = lock(request.sourceAccountId()); active(from); debit(from, op.getAmount()); }
            case TRANSFER -> {
                Long a = request.sourceAccountId(), b = request.destinationAccountId();
                Account first = lock(Math.min(a,b)), second = lock(Math.max(a,b));
                Account from = a.equals(first.getId()) ? first : second, to = b.equals(first.getId()) ? first : second;
                active(from); active(to); debit(from, op.getAmount()); to.setBalance(to.getBalance().add(op.getAmount()));
            }
        }
        op.setStatus(AccountOperationStatus.APPLIED); op.setCompletedAt(Instant.now());
        op.setResultSnapshot("APPLIED:" + op.getOperationId());
        operations.saveAndFlush(op);
        return AccountOperationResponse.from(op);
    }
    private AccountOperationResponse replay(AccountOperation op, String fingerprint) {
        if (!op.getRequestFingerprint().equals(fingerprint)) throw new OperationConflictException();
        return AccountOperationResponse.from(op);
    }
    private Account lock(Long id) { return accounts.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("Account not found")); }
    private void active(Account a) { if (!"ACTIVE".equalsIgnoreCase(a.getStatus())) throw new IllegalStateException("Account must be active"); }
    private void debit(Account a, java.math.BigDecimal amount) { if(a.getBalance().compareTo(amount)<0) throw new IllegalStateException("Insufficient balance"); a.setBalance(a.getBalance().subtract(amount)); }
    private void validate(AccountOperationRequest r) {
        if(r.operationId().isBlank() || r.operationId().length()>128 || r.transactionReference().length()>128 || r.actorId().length()>128) throw new IllegalArgumentException("Invalid operation identifiers");
        if(r.amount()==null || r.amount().signum()<=0) throw new IllegalArgumentException("Amount must be positive");
        r.amount().setScale(2,java.math.RoundingMode.UNNECESSARY);
        if(r.operationType()==AccountOperationType.DEPOSIT && (r.destinationAccountId()==null || r.sourceAccountId()!=null)) throw new IllegalArgumentException("Invalid deposit accounts");
        if(r.operationType()==AccountOperationType.WITHDRAWAL && (r.sourceAccountId()==null || r.destinationAccountId()!=null)) throw new IllegalArgumentException("Invalid withdrawal accounts");
        if(r.operationType()==AccountOperationType.TRANSFER && (r.sourceAccountId()==null || r.destinationAccountId()==null || r.sourceAccountId().equals(r.destinationAccountId()))) throw new IllegalArgumentException("Invalid transfer accounts");
    }
}
