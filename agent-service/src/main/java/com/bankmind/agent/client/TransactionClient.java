package com.bankmind.agent.client;

import com.bankmind.agent.dto.TransactionResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class TransactionClient {

    private final RestClient restClient;

    @Value("${banking.transaction.url}")
    private String transactionUrl;

    public TransactionClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public List<TransactionResponse> getTransactions(
            Long accountId,
            String token) {

        return restClient.get()
                .uri(transactionUrl
                        + "/transactions/account/{id}", accountId)
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(new ParameterizedTypeReference<
                        List<TransactionResponse>>() {});
    }
}