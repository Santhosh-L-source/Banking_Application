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

    private Account createTestAccount(Long userId, String type, java.math.BigDecimal initialBalance) {
        CreateAccountRequest req = new CreateAccountRequest();
        req.setUserId(userId);
        req.setAccountType(type);
        Account acc = accountService.createAccount(req);
        if (initialBalance.signum() > 0) {
            acc = accountService.credit(acc.getId(), initialBalance);
        }
        return acc;
    }

    @Test
    void creditAndDebitUpdateBalance() {
        Account acc = createTestAccount(101L, "SAVINGS", new java.math.BigDecimal("1000.0"));
        Account afterDebit = accountService.debit(acc.getId(), new java.math.BigDecimal("250.0"));
        assertThat(afterDebit.getBalance()).isEqualByComparingTo(new java.math.BigDecimal("750.0"));
    }

    @Test
    void transferFundsMovesBalanceAndRollsBackOnInsufficientFunds() {
        Account sender = createTestAccount(102L, "SAVINGS", new java.math.BigDecimal("1500.0"));
        Account receiver = createTestAccount(103L, "CURRENT", new java.math.BigDecimal("200.0"));

        accountService.transferFunds(sender.getId(), receiver.getAccountNumber(), new java.math.BigDecimal("500.0"));

        assertThat(accountRepository.findById(sender.getId()).orElseThrow().getBalance()).isEqualByComparingTo(new java.math.BigDecimal("1000.0"));
        assertThat(accountRepository.findById(receiver.getId()).orElseThrow().getBalance()).isEqualByComparingTo(new java.math.BigDecimal("700.0"));

        assertThatThrownBy(() -> accountService.transferFunds(sender.getId(), receiver.getAccountNumber(), new java.math.BigDecimal("5000.0")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient balance");

        assertThat(accountRepository.findById(sender.getId()).orElseThrow().getBalance()).isEqualByComparingTo(new java.math.BigDecimal("1000.0"));
        assertThat(accountRepository.findById(receiver.getId()).orElseThrow().getBalance()).isEqualByComparingTo(new java.math.BigDecimal("700.0"));
    }

    @Test
    void blockedAccountRejectsDebitAndTransferUntilUnblocked() {
        Account sender = createTestAccount(104L, "SAVINGS", new java.math.BigDecimal("1000.0"));
        Account receiver = createTestAccount(105L, "SAVINGS", new java.math.BigDecimal("0.0"));

        Account blocked = accountService.blockAccount(sender.getId());
        assertThat(blocked.getStatus()).isEqualTo("BLOCKED");

        assertThatThrownBy(() -> accountService.debit(sender.getId(), new java.math.BigDecimal("100.0")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> accountService.transferFunds(sender.getId(), receiver.getAccountNumber(), new java.math.BigDecimal("100.0")))
                .isInstanceOf(IllegalStateException.class);

        Account unblocked = accountService.unblockAccount(sender.getId());
        assertThat(unblocked.getStatus()).isEqualTo("Active");

        accountService.transferFunds(sender.getId(), receiver.getAccountNumber(), new java.math.BigDecimal("100.0"));
        assertThat(accountRepository.findById(sender.getId()).orElseThrow().getBalance()).isEqualByComparingTo(new java.math.BigDecimal("900.0"));
    }

    @Test
    void fractionalCentsAreRejectedWithoutChangingBalance() {
        Account account = createTestAccount(201L, "SAVINGS", new java.math.BigDecimal("10.00"));
        assertThatThrownBy(() -> accountService.debit(account.getId(), new java.math.BigDecimal("0.001")))
                .isInstanceOf(ArithmeticException.class);
        assertThat(accountService.getBalance(account.getId())).isEqualByComparingTo("10.00");
    }

    @Test
    void transferToBlockedRecipientLeavesBothBalancesUnchanged() {
        Account sender = createTestAccount(202L, "SAVINGS", new java.math.BigDecimal("10.00"));
        Account receiver = createTestAccount(203L, "SAVINGS", java.math.BigDecimal.ZERO);
        accountService.blockAccount(receiver.getId());
        assertThatThrownBy(() -> accountService.transferFunds(sender.getId(), receiver.getAccountNumber(), new java.math.BigDecimal("1.00")))
                .isInstanceOf(IllegalStateException.class);
        assertThat(accountService.getBalance(sender.getId())).isEqualByComparingTo("10.00");
        assertThat(accountService.getBalance(receiver.getId())).isEqualByComparingTo("0.00");
    }

    @Test
    void cardIssueBlockUnblockAndLimit() {
        Account acc = createTestAccount(106L, "SAVINGS", new java.math.BigDecimal("500.0"));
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
