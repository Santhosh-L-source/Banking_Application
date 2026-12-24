package com.bankmind.agent.workflow;

import com.bankmind.agent.workflow.AgentState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AgentStateTest {

    @Test
    void shouldInitializeAgentState() {

        AgentState state =
                new AgentState("Check balance", 1L);

        assertEquals("Check balance", state.message);
        assertEquals(1L, state.accountId);
        assertTrue(state.results.isEmpty());
        assertTrue(state.agentsUsed.isEmpty());
    }

    @Test
    void shouldStoreAgentResult() {

        AgentState state =
                new AgentState("Check balance", 1L);

        state.addResult(
                AgentType.ACCOUNT,
                "Balance is 25000"
        );

        assertEquals(
                "Balance is 25000",
                state.results.get("ACCOUNT")
        );

        assertEquals(
                List.of("ACCOUNT"),
                state.agentsUsed
        );
    }

    @Test
    void shouldStoreMultipleAgentResults() {

        AgentState state =
                new AgentState("Check account", 1L);

        state.addResult(AgentType.ACCOUNT, "Balance 25000");
        state.addResult(AgentType.FRAUD, "No risk indicators");

        assertEquals(2, state.results.size());

        assertEquals(
                List.of("ACCOUNT", "FRAUD"),
                state.agentsUsed
        );
    }
}