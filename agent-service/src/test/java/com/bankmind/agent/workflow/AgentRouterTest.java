package com.bankmind.agent.workflow;

import com.bankmind.agent.workflow.AgentRouter;
import com.bankmind.agent.workflow.AgentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AgentRouterTest {

    private AgentRouter agentRouter;

    @BeforeEach
    void setUp() {
        agentRouter = new AgentRouter();
    }

    @Test
    void shouldRouteToAccountAgent() {

        List<AgentType> result =
                agentRouter.route(List.of(AgentType.ACCOUNT));

        assertEquals(
                List.of(AgentType.ACCOUNT),
                result
        );
    }

    @Test
    void shouldExecuteTransactionBeforeFraud() {

        List<AgentType> result =
                agentRouter.route(List.of(AgentType.FRAUD));

        assertEquals(
                List.of(
                        AgentType.TRANSACTION,
                        AgentType.FRAUD
                ),
                result
        );
    }

    @Test
    void shouldExecuteTransactionBeforeFinancial() {

        List<AgentType> result =
                agentRouter.route(List.of(AgentType.FINANCIAL));

        assertEquals(
                List.of(
                        AgentType.TRANSACTION,
                        AgentType.FINANCIAL
                ),
                result
        );
    }

    @Test
    void shouldAvoidDuplicateAgents() {

        List<AgentType> result = agentRouter.route(
                List.of(
                        AgentType.TRANSACTION,
                        AgentType.FRAUD,
                        AgentType.FINANCIAL
                )
        );

        assertEquals(
                List.of(
                        AgentType.TRANSACTION,
                        AgentType.FRAUD,
                        AgentType.FINANCIAL
                ),
                result
        );
    }

    @Test
    void shouldHandleMultipleAgents() {

        List<AgentType> result = agentRouter.route(
                List.of(
                        AgentType.ACCOUNT,
                        AgentType.FRAUD,
                        AgentType.FINANCIAL,
                        AgentType.SUPPORT
                )
        );

        assertEquals(
                List.of(
                        AgentType.ACCOUNT,
                        AgentType.TRANSACTION,
                        AgentType.FRAUD,
                        AgentType.FINANCIAL,
                        AgentType.SUPPORT
                ),
                result
        );
    }
}