package com.bankmind.agent.agents;

import com.bankmind.agent.workflow.AgentType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SupervisorAgentTest {
    private final SupervisorAgent supervisor = new SupervisorAgent();

    @Test void routesLiveBalanceAndPolicyToAccountAndSupport() {
        List<AgentType> agents = supervisor.identifyAgents("Can I withdraw ₹10,000 without violating my minimum balance policy?");
        assertTrue(agents.containsAll(List.of(AgentType.ACCOUNT, AgentType.SUPPORT, AgentType.TRANSACTION)));
    }

    @Test void defaultsUnknownQuestionsToSupport() {
        assertTrue(supervisor.identifyAgents("Hello").contains(AgentType.SUPPORT));
    }
}
