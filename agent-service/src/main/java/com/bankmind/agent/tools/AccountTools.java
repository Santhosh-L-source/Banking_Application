package com.bankmind.agent.tools;

import com.bankmind.agent.client.AccountClient;
import com.bankmind.agent.dto.AccountResponse;
import dev.langchain4j.agent.tool.Tool;

public class AccountTools {

    private final AccountClient accountClient;
    private final Long accountId;
    private final String token;

    public AccountTools(AccountClient accountClient,
                        Long accountId,
                        String token) {

        this.accountClient = accountClient;
        this.accountId = accountId;
        this.token = token;
    }

    @Tool("Retrieve the authorized user's account details and balance")
    public AccountResponse getAccountDetails() {

        return accountClient.getAccount(accountId, token);
    }
}
