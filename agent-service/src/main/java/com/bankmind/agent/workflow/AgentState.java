package com.bankmind.agent.workflow;

import com.bankmind.agent.dto.TransactionResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

public class AgentState {

    public final String message;
    public final Long accountId;

    public List<TransactionResponse> transactions;

    public final List<String> agentsUsed =
            new ArrayList<>();

    public final Map<String, String> results =
            new LinkedHashMap<>();

    public AgentState(String message, Long accountId) {

        this.message = message;
        this.accountId = accountId;
    }

    public void addResult(AgentType agent, String result) {

        agentsUsed.add(agent.name());
        results.put(agent.name(), result);
    }
}