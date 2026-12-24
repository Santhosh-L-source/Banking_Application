package com.bankmind.agent.controller;

import com.bankmind.agent.dto.ChatRequest;
import com.bankmind.agent.dto.ChatResponse;
import com.bankmind.agent.workflow.ChatService;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agent")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/chat")
    public ChatResponse chat(
            @Valid @RequestBody ChatRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return chatService.chat(request, jwt);
    }
}