package com.example.account_service;

import com.example.account_service.dto.CreateAccountRequest;
import com.example.account_service.entity.Account;
import com.example.account_service.entity.Card;
import com.example.account_service.repository.AccountRepository;
import com.example.account_service.services.AccountService;
import com.example.account_service.services.CardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class AccountServiceTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private CardService cardService;

    @Autowired
    private AccountRepository accountRepository;

    private Account createTestAccount(Long userId, String type, double initialBalance) {
        CreateAccountRequest req = new CreateAccountRequest();
        req.setUserId(userId);
        req.setAccountType(type);
        Account acc = accountService.createAccount(req);
        if (initialBalance > 0) {
            acc = accountService.credit(acc.getId(), initialBalance);
        }
        return acc;
    }

    @Test
    void creditAndDebitUpdateBalance() {
        Account acc = createTestAccount(101L, "SAVINGS", 1000.0);
        Account afterDebit = accountService.debit(acc.getId(), 250.0);
        assertThat(afterDebit.getBalance()).isEqualTo(750.0);
    }

    @Test
    void transferFundsMovesBalanceAndRollsBackOnInsufficientFunds() {
        Account sender = createTestAccount(102L, "SAVINGS", 1500.0);
        Account receiver = createTestAccount(103L, "CURRENT", 200.0);

        accountService.transferFunds(sender.getId(), receiver.getAccountNumber(), 500.0);

        assertThat(accountRepository.findById(sender.getId()).orElseThrow().getBalance()).isEqualTo(1000.0);
        assertThat(accountRepository.findById(receiver.getId()).orElseThrow().getBalance()).isEqualTo(700.0);

        assertThatThrownBy(() -> accountService.transferFunds(sender.getId(), receiver.getAccountNumber(), 5000.0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient balance");

        assertThat(accountRepository.findById(sender.getId()).orElseThrow().getBalance()).isEqualTo(1000.0);
        assertThat(accountRepository.findById(receiver.getId()).orElseThrow().getBalance()).isEqualTo(700.0);
    }

    @Test
    void blockedAccountRejectsDebitAndTransferUntilUnblocked() {
        Account sender = createTestAccount(104L, "SAVINGS", 1000.0);
        Account receiver = createTestAccount(105L, "SAVINGS", 0.0);

        Account blocked = accountService.blockAccount(sender.getId());
        assertThat(blocked.getStatus()).isEqualTo("BLOCKED");

        assertThatThrownBy(() -> accountService.debit(sender.getId(), 100.0))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> accountService.transferFunds(sender.getId(), receiver.getAccountNumber(), 100.0))
                .isInstanceOf(IllegalStateException.class);

        Account unblocked = accountService.unblockAccount(sender.getId());
        assertThat(unblocked.getStatus()).isEqualTo("Active");

        accountService.transferFunds(sender.getId(), receiver.getAccountNumber(), 100.0);
        assertThat(accountRepository.findById(sender.getId()).orElseThrow().getBalance()).isEqualTo(900.0);
    }

    @Test
    void cardIssueBlockUnblockAndLimit() {
        Account acc = createTestAccount(106L, "SAVINGS", 500.0);
        Card card = cardService.issueCard(acc.getId(), "CREDIT", 75000.0);
        assertThat(card.getCardType()).isEqualTo("CREDIT");
        assertThat(card.getStatus()).isEqualTo("ACTIVE");
        assertThat(card.getDailyLimit()).isEqualTo(75000.0);

        Card blocked = cardService.updateCardStatus(card.getId(), "BLOCKED");
        assertThat(blocked.getStatus()).isEqualTo("BLOCKED");

        Card updatedLimit = cardService.updateDailyLimit(card.getId(), 100000.0);
        assertThat(updatedLimit.getDailyLimit()).isEqualTo(100000.0);
    }
}
