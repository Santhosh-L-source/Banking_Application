package com.example.account_service.controller;

import com.example.account_service.entity.Card;
import com.example.account_service.services.CardService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/cards")
public class CardController {

    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    @PostMapping
    public ResponseEntity<Card> issueCard(
            @RequestParam Long accountId,
            @RequestParam(defaultValue = "DEBIT") String cardType,
            @RequestParam(required = false) Double dailyLimit) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cardService.issueCard(accountId, cardType, dailyLimit));
    }

    @GetMapping
    public ResponseEntity<List<Card>> getAllCards() {
        return ResponseEntity.ok(cardService.getAllCards());
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Card>> getCardsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(cardService.getCardsByUser(userId));
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<Card>> getCardsByAccount(@PathVariable Long accountId) {
        return ResponseEntity.ok(cardService.getCardsByAccount(accountId));
    }

    @PutMapping("/{cardId}/block")
    public ResponseEntity<Card> blockCard(@PathVariable Long cardId) {
        return ResponseEntity.ok(cardService.updateCardStatus(cardId, "BLOCKED"));
    }

    @PutMapping("/{cardId}/unblock")
    public ResponseEntity<Card> unblockCard(@PathVariable Long cardId) {
        return ResponseEntity.ok(cardService.updateCardStatus(cardId, "ACTIVE"));
    }

    @PutMapping("/{cardId}/limit")
    public ResponseEntity<Card> updateLimit(@PathVariable Long cardId, @RequestParam Double dailyLimit) {
        return ResponseEntity.ok(cardService.updateDailyLimit(cardId, dailyLimit));
    }
}
