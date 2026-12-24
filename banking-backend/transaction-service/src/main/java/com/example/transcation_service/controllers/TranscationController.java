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

    @PostMapping("/deposit")
    public ResponseEntity<Transcation> deposit(@RequestBody DepositRequest request) {
        Transcation transcation = transcationService.deposit(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(transcation);
    }

    @PostMapping("/withdraw")
    public ResponseEntity<Transcation> withdraw(@RequestBody WithdrawRequest request) {
        Transcation transcation = transcationService.withdraw(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(transcation);
    }

    @PostMapping("/transfer")
    public ResponseEntity<Transcation> transfer(@RequestBody TransferRequest request) {
        Transcation transcation = transcationService.transfer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(transcation);
    }

    @GetMapping("/account/{accountId}")
    public ResponseEntity<List<Transcation>> getAccountTranscations(@PathVariable Long accountId) {
        List<Transcation> transcationList = transcationService.getAccountTranscations(accountId);
        return ResponseEntity.ok(transcationList);
    }

    @GetMapping("/{transcationId}")
    public ResponseEntity<Transcation> getTranscations(@PathVariable Long transcationId) {
        Transcation transcation = transcationService.getTranscations(transcationId);
        return ResponseEntity.ok(transcation);
    }

    @GetMapping("/account/{accountId}/estatement")
    public ResponseEntity<String> issueEStatement(@PathVariable Long accountId) {
        String statement = transcationService.generateEStatement(accountId);
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=estatement-account-" + accountId + ".txt")
                .body(statement);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleBusinessException(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ex.getMessage());
    }
}

