package com.bankmind.agent.client;

import com.bankmind.agent.dto.AccountResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AccountClient {

    private final RestClient restClient;

    @Value("${banking.account.url}")
    private String accountUrl;

    public AccountClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public AccountResponse getAccount(
            Long accountId,
            String token) {

        return restClient.get()
                .uri(accountUrl + "/accounts/{id}", accountId)
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(AccountResponse.class);
    }
}