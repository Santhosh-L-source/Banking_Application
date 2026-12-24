package com.bankmind.agent.tools;

import com.bankmind.agent.client.TransactionClient;
import com.bankmind.agent.dto.TransactionResponse;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

public class TransactionTools {

    private final TransactionClient transactionClient;
    private final Long accountId;
    private final String token;

    public TransactionTools(TransactionClient transactionClient,
                            Long accountId,
                            String token) {

        this.transactionClient = transactionClient;
        this.accountId = accountId;
        this.token = token;
    }

    @Tool("Retrieve the authorized account's transaction history")
    public List<TransactionResponse> getTransactions() {

        return transactionClient.getTransactions(accountId, token);
    }
}
