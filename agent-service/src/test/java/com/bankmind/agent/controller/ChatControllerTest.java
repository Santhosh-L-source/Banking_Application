package com.bankmind.agent.controller;

import com.bankmind.agent.dto.ChatRequest;
import com.bankmind.agent.dto.ChatResponse;
import com.bankmind.agent.workflow.ChatService;
import com.bankmind.agent.security.SecurityConfig;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChatController.class)
@Import(SecurityConfig.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @Test
    void shouldReturnChatResponse() throws Exception {

        when(chatService.chat(
                any(ChatRequest.class),
                any(Jwt.class)))
                .thenReturn(
                        new ChatResponse(
                                "Your balance is 25000",
                                List.of("ACCOUNT")
                        )
                );

        mockMvc.perform(
                        post("/api/agent/chat")
                                .with(jwt().jwt(jwt ->
                                        jwt.claim("userId", 101L)))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "message": "Check balance",
                                    "accountId": 1
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.response")
                                .value("Your balance is 25000")
                )
                .andExpect(
                        jsonPath("$.agentsUsed[0]")
                                .value("ACCOUNT")
                );
    }

    @Test
    void shouldRejectEmptyMessage() throws Exception {

        mockMvc.perform(
                        post("/api/agent/chat")
                                .with(jwt())
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "message": "",
                                    "accountId": 1
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }

    @Test
    void shouldRejectInvalidAccountId() throws Exception {

        mockMvc.perform(
                        post("/api/agent/chat")
                                .with(jwt())
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                    "message": "Check balance",
                                    "accountId": -1
                                }
                                """)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }
}