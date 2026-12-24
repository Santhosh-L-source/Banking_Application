package com.bankmind.agent.workflow;

import com.bankmind.agent.client.AccountClient;
import com.bankmind.agent.dto.AccountResponse;
import com.bankmind.agent.dto.ChatRequest;
import com.bankmind.agent.dto.ChatResponse;
import com.bankmind.agent.workflow.AgentOrchestrator;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final AgentOrchestrator orchestrator;
    private final AccountClient accountClient;

    public ChatService(AgentOrchestrator orchestrator,
                       AccountClient accountClient) {

        this.orchestrator = orchestrator;
        this.accountClient = accountClient;
    }

    public ChatResponse chat(ChatRequest request, Jwt jwt) {

        Long userId = jwt.getClaim("userId") instanceof Number id
                ? id.longValue()
                : null;

        if (userId == null) {
            throw new AccessDeniedException("Invalid user identity");
        }

        AccountResponse account = accountClient.getAccount(
                request.accountId(),
                jwt.getTokenValue()
        );

        if (account == null
                || !userId.equals(account.userId())) {

            throw new AccessDeniedException("Unauthorized account");
        }

        return orchestrator.execute(
                request.message(),
                request.accountId(),
                jwt.getTokenValue(),
                account
        );
    }
}
