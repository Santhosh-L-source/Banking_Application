package com.example.account_service.controller;

import com.example.account_service.dto.CreateAccountRequest;
import com.example.account_service.entity.Account;
import com.example.account_service.services.AccountService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/accounts")
public class AccountController
{
    @Autowired
    private AccountService accountService;
    @PostMapping
    public ResponseEntity<Account> createAccout(@RequestBody CreateAccountRequest request)
    {
       Account account=accountService.createAccount(request);
       return ResponseEntity
              .status(HttpStatus.CREATED)
              .body(account);
    }
    @GetMapping("/{accountId}")
    public ResponseEntity<Account> getAccount(@PathVariable Long accountId)
    {
        Account account=accountService.getAccount(accountId);
        return ResponseEntity.ok(account);
    }
    @GetMapping("/{accountId}/balance")
    public ResponseEntity<Double> getBalance(@PathVariable Long accountId)
    {
        Double balance=accountService.getBalance(accountId);
        return ResponseEntity.ok(balance);
    }
    @PutMapping("/{accountId}")
    public ResponseEntity<Account> updateAccountDetails(@PathVariable Long accountId,@RequestBody CreateAccountRequest request)
    {
        Account account=accountService.updateAccountDetails(accountId,request);
        return ResponseEntity.ok(account);
    }
    @DeleteMapping("/{accountId}")
    public ResponseEntity<String> deleteAccount(@PathVariable Long accountId)
    {
        accountService.deleteAccount(accountId);
        return ResponseEntity.ok("Account Closed Successfully");
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<Account> getAccountByUserId(@PathVariable Long userId)
    {
        return ResponseEntity.ok(accountService.getAccountByUserId(userId));
    }

    @GetMapping("/user/{userId}/all")
    public ResponseEntity<java.util.List<Account>> getAccountsByUserId(@PathVariable Long userId)
    {
        return ResponseEntity.ok(accountService.getAccountsByUserId(userId));
    }

    @GetMapping("/number/{accountNumber}")
    public ResponseEntity<Account> getAccountByNumber(@PathVariable String accountNumber)
    {
        return ResponseEntity.ok(accountService.getAccountByNumber(accountNumber));
    }

    @PostMapping("/transfer")
    public ResponseEntity<String> transferFunds(@RequestParam Long fromAccountId,
                                                @RequestParam String toAccountNumber,
                                                @RequestParam Double amount)
    {
        accountService.transferFunds(fromAccountId, toAccountNumber, amount);
        return ResponseEntity.ok("Transfer completed successfully");
    }

    @PostMapping("/{accountId}/credit")
    public ResponseEntity<Account> credit(@PathVariable Long accountId, @RequestParam Double amount)
    {
        return ResponseEntity.ok(accountService.credit(accountId, amount));
    }

    @PostMapping("/{accountId}/debit")
    public ResponseEntity<Account> debit(@PathVariable Long accountId, @RequestParam Double amount)
    {
        return ResponseEntity.ok(accountService.debit(accountId, amount));
    }

    @PutMapping("/{accountId}/block")
    public ResponseEntity<Account> blockAccount(@PathVariable Long accountId)
    {
        return ResponseEntity.ok(accountService.blockAccount(accountId));
    }

    @PutMapping("/{accountId}/unblock")
    public ResponseEntity<Account> unblockAccount(@PathVariable Long accountId)
    {
        return ResponseEntity.ok(accountService.unblockAccount(accountId));
    }

    @GetMapping
    public ResponseEntity<java.util.List<Account>> getAllAccounts()
    {
        return ResponseEntity.ok(accountService.getAllAccounts());
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class, RuntimeException.class})
    public ResponseEntity<String> handleBusinessException(RuntimeException ex)
    {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ex.getMessage());
    }
}
