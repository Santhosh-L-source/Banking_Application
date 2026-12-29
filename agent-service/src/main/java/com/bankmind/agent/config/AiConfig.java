package com.bankmind.agent.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class AiConfig {

    @Bean
    @Primary
    public ChatModel chatModel(
            @Value("${spring.ai.groq.api-key:}") String groqApiKey,
            @Value("${spring.ai.groq.base-url:https://api.groq.com/openai/v1}") String groqBaseUrl,
            @Value("${spring.ai.groq.model:llama-3.3-70b-versatile}") String groqModel,
            @Value("${spring.ai.groq.temperature:0.2}") double groqTemperature) {

        if (groqApiKey == null || groqApiKey.isBlank()) {
            throw new IllegalStateException("GROQ_API_KEY must be configured.");
        }

        return OpenAiChatModel.builder()
                .baseUrl(groqBaseUrl)
                .apiKey(groqApiKey)
                .modelName(groqModel)
                .temperature(groqTemperature)
                .build();
    }
}
