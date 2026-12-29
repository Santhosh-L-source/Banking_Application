package com.example.transcation_service.services;

import com.example.transcation_service.dto.DepositRequest;
import com.example.transcation_service.dto.TransferRequest;
import com.example.transcation_service.dto.WithdrawRequest;
import com.example.transcation_service.entity.Transcation;
import com.example.transcation_service.repository.TranscationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TranscationService {

    @Autowired
    private TranscationRepository transcationRepository;

    private final RestClient restClient;
    private final String accountServiceUrl;

    @Autowired
    public TranscationService(
            RestClient.Builder restClientBuilder,
            @Value("${services.account.url:http://localhost:8082}") String accountServiceUrl) {
        this.restClient = restClientBuilder.requestFactory(com.example.transcation_service.idempotency.AccountRequestFactory.create()).build();
        this.accountServiceUrl = accountServiceUrl;
    }

    private record AccountDto(Long id, String accountNumber, java.math.BigDecimal balance, String status) {}

    public Transcation deposit(DepositRequest request) {
        if (request.getAccountId() == null) {
            throw new RuntimeException("Account ID is required");
        }
        if (request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new RuntimeException("Deposit Amount must be greater than 0");
        }
        callAccountCreditOrDebit(request.getAccountId(), "credit", request.getAmount());

        Transcation transcation = new Transcation();
        transcation.setFromAccountId(null);
        transcation.setToAccountId(request.getAccountId());
        transcation.setAmount(request.getAmount());
        transcation.setType("DEPOSIT");
        transcation.setStatus("SUCCESS");
        transcation.setCreatedAt(LocalDateTime.now());
        return transcationRepository.save(transcation);
    }

    public Transcation withdraw(WithdrawRequest request) {
        if (request.getAccountId() == null) {
            throw new RuntimeException("Account ID is required");
        }
        if (request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new RuntimeException("Withdraw Amount must be greater than 0");
        }
        callAccountCreditOrDebit(request.getAccountId(), "debit", request.getAmount());

        Transcation transcation = new Transcation();
        transcation.setFromAccountId(request.getAccountId());
        transcation.setToAccountId(null);
        transcation.setAmount(request.getAmount());
        transcation.setType("WITHDRAW");
        transcation.setStatus("SUCCESS");
        transcation.setCreatedAt(LocalDateTime.now());
        return transcationRepository.save(transcation);
    }

    public Transcation transfer(TransferRequest request) {
        boolean hasToNumber = request.getToAccountNumber() != null && !request.getToAccountNumber().isBlank();
        if (request.getFromAccountId() == null || (request.getToAccountId() == null && !hasToNumber)) {
            throw new RuntimeException("From account ID and recipient account ID or number are required");
        }
        if (request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new RuntimeException("Transfer Amount must be greater than 0");
        }
        Long resolvedToAccountId;
        try {
            AccountDto toAccount = hasToNumber
                    ? restClient.get()
                            .uri(accountServiceUrl + "/accounts/number/{accountNumber}", request.getToAccountNumber().trim())
                            .retrieve()
                            .body(AccountDto.class)
                    : restClient.get()
                            .uri(accountServiceUrl + "/accounts/{id}", request.getToAccountId())
                            .retrieve()
                            .body(AccountDto.class);
            if (toAccount == null || toAccount.id() == null || toAccount.accountNumber() == null) {
                throw new RuntimeException("Recipient account not found");
            }
            if (request.getFromAccountId().equals(toAccount.id())) {
                throw new RuntimeException("From and To account cannot be the same");
            }
            resolvedToAccountId = toAccount.id();
            restClient.post()
                    .uri(accountServiceUrl + "/accounts/transfer?fromAccountId={fromId}&toAccountNumber={toNum}&amount={amount}",
                            request.getFromAccountId(), toAccount.accountNumber(), request.getAmount())
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            String msg = ex.getResponseBodyAsString();
            throw new RuntimeException(msg != null && !msg.isBlank() ? msg : ex.getMessage());
        }

        Transcation transcation = new Transcation();
        transcation.setFromAccountId(request.getFromAccountId());
        transcation.setToAccountId(resolvedToAccountId);
        transcation.setAmount(request.getAmount());
        transcation.setType("TRANSFER");
        transcation.setStatus("SUCCESS");
        transcation.setCreatedAt(LocalDateTime.now());
        return transcationRepository.save(transcation);
    }

    private void callAccountCreditOrDebit(Long accountId, String operation, java.math.BigDecimal amount) {
        try {
            restClient.post()
                    .uri(accountServiceUrl + "/accounts/{accountId}/" + operation + "?amount={amount}",
                            accountId, amount)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            String msg = ex.getResponseBodyAsString();
            throw new RuntimeException(msg != null && !msg.isBlank() ? msg : ex.getMessage());
        }
    }

    public List<Transcation> getAccountTranscations(@PathVariable Long accountId) {
        return transcationRepository.findByFromAccountIdOrToAccountId(accountId, accountId);
    }

    public Transcation getTranscations(@PathVariable Long transcationId) {
        return transcationRepository.findById(transcationId)
                .orElseThrow(() -> new RuntimeException("Transcation Not Found"));
    }

    public String generateEStatement(Long accountId) {
        List<Transcation> txs = transcationRepository.findByFromAccountIdOrToAccountId(accountId, accountId);
        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("                 SAFEPAY BANK - E-STATEMENT                 \n");
        sb.append("============================================================\n");
        sb.append("Account ID   : ").append(accountId).append("\n");
        sb.append("Generated At : ").append(LocalDateTime.now()).append("\n");
        sb.append("Total Entries: ").append(txs.size()).append("\n");
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("%-6s %-10s %-12s %-10s %-20s%n", "ID", "TYPE", "AMOUNT(INR)", "STATUS", "TIMESTAMP"));
        sb.append("------------------------------------------------------------\n");
        if (txs.isEmpty()) {
            sb.append("No transactions recorded for this account.\n");
        } else {
            for (Transcation tx : txs) {
                sb.append(String.format("%-6d %-10s %-12.2f %-10s %-20s%n",
                        tx.getId(), tx.getType(), tx.getAmount(), tx.getStatus(), tx.getCreatedAt()));
            }
        }
        sb.append("============================================================\n");
        return sb.toString();
    }
}

