package com.bankmind.agent.service;

import com.bankmind.agent.client.AccountClient;
import com.bankmind.agent.dto.*;
import com.bankmind.agent.workflow.AgentOrchestrator;
import com.bankmind.agent.workflow.ChatService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private AgentOrchestrator orchestrator;

    @Mock
    private AccountClient accountClient;

    @Mock
    private Jwt jwt;

    @InjectMocks
    private ChatService chatService;

    @Test
    void shouldAllowAuthorizedAccount() {

        ChatRequest request =
                new ChatRequest("Check my balance", 1L);

        when(jwt.getClaim("userId")).thenReturn(101L);
        when(jwt.getTokenValue()).thenReturn("test-token");

        AccountResponse account = new AccountResponse(
                1L,
                101L,
                "1234567890",
                "SAVINGS",
                new BigDecimal("25000"),
                "ACTIVE"
        );

        when(accountClient.getAccount(1L, "test-token"))
                .thenReturn(account);

        when(orchestrator.execute(
                "Check my balance", 1L, "test-token", account))
                .thenReturn(new ChatResponse(
                        "Your balance is 25000",
                        List.of("ACCOUNT")
                ));

        ChatResponse response =
                chatService.chat(request, jwt);

        assertEquals(
                "Your balance is 25000",
                response.response()
        );
    }

    @Test
    void shouldRejectUnauthorizedAccount() {

        ChatRequest request =
                new ChatRequest("Check balance", 1L);

        when(jwt.getClaim("userId")).thenReturn(999L);
        when(jwt.getTokenValue()).thenReturn("test-token");

        AccountResponse account = new AccountResponse(
                1L,
                101L,
                "1234567890",
                "SAVINGS",
                new BigDecimal("25000"),
                "ACTIVE"
        );

        when(accountClient.getAccount(1L, "test-token"))
                .thenReturn(account);

        assertThrows(
                AccessDeniedException.class,
                () -> chatService.chat(request, jwt)
        );

        verifyNoInteractions(orchestrator);
    }
}
