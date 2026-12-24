package com.example.account_service.services;

import com.example.account_service.entity.Account;
import com.example.account_service.entity.Card;
import com.example.account_service.repository.AccountRepository;
import com.example.account_service.repository.CardRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Service
public class CardService {

    private final CardRepository cardRepository;
    private final AccountRepository accountRepository;

    public CardService(CardRepository cardRepository, AccountRepository accountRepository) {
        this.cardRepository = cardRepository;
        this.accountRepository = accountRepository;
    }

    public Card issueCard(Long accountId, String cardType, Double dailyLimit) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account Not Found"));
        Card card = new Card();
        card.setAccountId(account.getId());
        card.setUserId(account.getUserId());
        card.setCardNumber(generateCardNumber());
        card.setCardType(cardType != null && cardType.equalsIgnoreCase("CREDIT") ? "CREDIT" : "DEBIT");
        card.setStatus("ACTIVE");
        card.setDailyLimit(dailyLimit != null && dailyLimit > 0 ? dailyLimit : 50000.0);
        card.setExpiryDate(LocalDate.now().plusYears(5));
        card.setCreatedAt(LocalDateTime.now());
        return cardRepository.save(card);
    }

    public List<Card> getCardsByUser(Long userId) {
        return cardRepository.findByUserId(userId);
    }

    public List<Card> getCardsByAccount(Long accountId) {
        return cardRepository.findByAccountId(accountId);
    }

    public List<Card> getAllCards() {
        return cardRepository.findAll();
    }

    public Card updateCardStatus(Long cardId, String status) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card Not Found"));
        card.setStatus(status);
        return cardRepository.save(card);
    }

    public Card updateDailyLimit(Long cardId, Double dailyLimit) {
        if (dailyLimit == null || dailyLimit <= 0) {
            throw new IllegalArgumentException("Daily limit must be positive");
        }
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card Not Found"));
        card.setDailyLimit(dailyLimit);
        return cardRepository.save(card);
    }

    private String generateCardNumber() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder("4532");
        for (int i = 0; i < 12; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
