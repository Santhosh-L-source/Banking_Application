package com.example.account_service.services;
import com.example.account_service.repository.AccountRepository;
import com.example.account_service.dto.CreateAccountRequest;
import com.example.account_service.entity.Account;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Random;

@Service
public class AccountService
{
    @Autowired
    private AccountRepository accountRepository;
    public Account createAccount(CreateAccountRequest request)
    {
        Account account=new Account();
        account.setUserId(request.getUserId());
        account.setAccountType(request.getAccountType());
        account.setAccountNumber(generateAccountNumber());
        account.setBalance(java.math.BigDecimal.ZERO);
        account.setStatus("Active");
        account.setCreatedAt(LocalDateTime.now());
        return accountRepository.save(account);
    }
    public Account getAccount(Long accountId)
    {
        return accountRepository.findById(accountId)
                .orElseThrow(()->new RuntimeException("Account Not Found"));
    }
    public java.math.BigDecimal getBalance(Long accountId)
    {
        Account account=accountRepository.findById(accountId)
                .orElseThrow(()->new RuntimeException("Account Not Found"));
        return account.getBalance();
    }
    public Account updateAccountDetails(Long accountId,CreateAccountRequest request)
    {
        Account account=accountRepository.findById(accountId)
                .orElseThrow(()->new RuntimeException("Account Not Found"));
        account.setAccountType(request.getAccountType());
        return accountRepository.save(account);
    }
    public void deleteAccount(Long accountId)
    {
        Account account=accountRepository.findById(accountId)
                .orElseThrow(()->new RuntimeException("Account Not Found"));
        account.setStatus("CLOSED");
        accountRepository.save(account);
    }
    private String generateAccountNumber()
    {
        Random random=new Random();
        long num=1000000000L+random.nextLong(900000000L);
        return String.valueOf(num);
    }

    public Account getAccountByUserId(Long userId)
    {
        return accountRepository.findAllByUserId(userId).stream()
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Account Not Found for userId: " + userId));
    }

    public java.util.List<Account> getAccountsByUserId(Long userId)
    {
        return accountRepository.findAllByUserId(userId);
    }

    public Account getAccountByNumber(String accountNumber)
    {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new RuntimeException("Account Not Found for accountNumber: " + accountNumber));
    }

    @org.springframework.transaction.annotation.Transactional
    public void transferFunds(Long fromAccountId, String toAccountNumber, java.math.BigDecimal amount)
    {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive");
        }
        amount = amount.setScale(2, java.math.RoundingMode.UNNECESSARY);
        Account toMeta = accountRepository.findByAccountNumber(toAccountNumber)
                .orElseThrow(() -> new RuntimeException("Recipient Account Not Found: " + toAccountNumber));
        if (fromAccountId.equals(toMeta.getId())) {
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }

        // Lock in ascending accountId order to prevent deadlocks
        Long firstId = Math.min(fromAccountId, toMeta.getId());
        Long secondId = Math.max(fromAccountId, toMeta.getId());
        Account firstLocked = accountRepository.findByIdForUpdate(firstId)
                .orElseThrow(() -> new RuntimeException("Account Not Found: " + firstId));
        Account secondLocked = accountRepository.findByIdForUpdate(secondId)
                .orElseThrow(() -> new RuntimeException("Account Not Found: " + secondId));

        Account from = fromAccountId.equals(firstLocked.getId()) ? firstLocked : secondLocked;
        Account to = toMeta.getId().equals(firstLocked.getId()) ? firstLocked : secondLocked;

        if ("BLOCKED".equalsIgnoreCase(from.getStatus()) || "CLOSED".equalsIgnoreCase(from.getStatus())) {
            throw new IllegalStateException("Source account is " + from.getStatus());
        }
        requireActive(to);
        if (from.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException("Insufficient balance");
        }
        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));
        accountRepository.save(from);
        accountRepository.save(to);
    }

    @org.springframework.transaction.annotation.Transactional
    public Account credit(Long accountId, java.math.BigDecimal amount)
    {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Credit amount must be positive");
        }
        amount = amount.setScale(2, java.math.RoundingMode.UNNECESSARY);
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new RuntimeException("Account Not Found"));
        requireActive(account);
        account.setBalance(account.getBalance().add(amount));
        return accountRepository.save(account);
    }

    @org.springframework.transaction.annotation.Transactional
    public Account debit(Long accountId, java.math.BigDecimal amount)
    {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Debit amount must be positive");
        }
        amount = amount.setScale(2, java.math.RoundingMode.UNNECESSARY);
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new RuntimeException("Account Not Found"));
        if ("BLOCKED".equalsIgnoreCase(account.getStatus()) || "CLOSED".equalsIgnoreCase(account.getStatus())) {
            throw new IllegalStateException("Account is " + account.getStatus());
        }
        if (account.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException("Insufficient balance");
        }
        account.setBalance(account.getBalance().subtract(amount));
        return accountRepository.save(account);
    }

    public Account blockAccount(Long accountId)
    {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account Not Found"));
        account.setStatus("BLOCKED");
        return accountRepository.save(account);
    }

    public Account unblockAccount(Long accountId)
    {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account Not Found"));
        account.setStatus("Active");
        return accountRepository.save(account);
    }

    public java.util.List<Account> getAllAccounts()
    {
        return accountRepository.findAll();
    }
    private static void requireActive(Account account) {
        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new IllegalStateException("Account must be active");
        }
    }
}
