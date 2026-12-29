package com.bankmind.agent.config;

import dev.langchain4j.model.chat.ChatModel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AIConfigTest {

    @Test
    void shouldCreateChatModelWhenGroqConfigured() {
        AiConfig config = new AiConfig();

        ChatModel model = config.chatModel(
                "test-groq-key",
                "https://api.groq.com/openai/v1",
                "llama-3.3-70b-versatile",
                0.2
        );

        assertNotNull(model);
    }

    @Test
    void shouldFailWhenGroqApiKeyMissing() {
        AiConfig config = new AiConfig();

        assertThrows(IllegalStateException.class, () ->
                config.chatModel(
                        "",
                        "https://api.groq.com/openai/v1",
                        "llama-3.3-70b-versatile",
                        0.2
                ));
    }
}
