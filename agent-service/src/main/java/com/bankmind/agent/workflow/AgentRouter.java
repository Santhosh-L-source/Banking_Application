package com.bankmind.agent.workflow;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Component
public class AgentRouter {

    public List<AgentType> route(List<AgentType> agents) {

        LinkedHashSet<AgentType> executionOrder =
                new LinkedHashSet<>();

        if (agents.contains(AgentType.ACCOUNT)) {

            executionOrder.add(AgentType.ACCOUNT);
        }

        if (agents.contains(AgentType.TRANSACTION)
                || agents.contains(AgentType.FRAUD)
                || agents.contains(AgentType.FINANCIAL)) {

            executionOrder.add(AgentType.TRANSACTION);
        }

        if (agents.contains(AgentType.FRAUD)) {

            executionOrder.add(AgentType.FRAUD);
        }

        if (agents.contains(AgentType.FINANCIAL)) {

            executionOrder.add(AgentType.FINANCIAL);
        }

        if (agents.contains(AgentType.SUPPORT)) {

            executionOrder.add(AgentType.SUPPORT);
        }

        return new ArrayList<>(executionOrder);
    }
}