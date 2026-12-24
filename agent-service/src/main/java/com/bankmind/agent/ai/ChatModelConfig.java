package com.bankmind.agent.ai;
import dev.langchain4j.model.chat.ChatModel;import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;import org.springframework.context.annotation.*;import java.time.Duration;
@Configuration public class ChatModelConfig {
 @Bean ChatModel chatModel(@Value("${GROQ_API_KEY:}")String groq,@Value("${GROQ_MODEL:openai/gpt-oss-20b}")String groqModel,@Value("${OPENAI_API_KEY:}")String openAi,@Value("${OPENAI_MODEL:gpt-4o-mini}")String openAiModel){
  if(!groq.isBlank())return OpenAiChatModel.builder().baseUrl("https://api.groq.com/openai/v1").apiKey(groq).modelName(groqModel).temperature(0.2).timeout(Duration.ofSeconds(40)).maxRetries(1).build();
  if(!openAi.isBlank())return OpenAiChatModel.builder().apiKey(openAi).modelName(openAiModel).temperature(0.2).timeout(Duration.ofSeconds(40)).maxRetries(1).build();
  throw new IllegalStateException("Configure GROQ_API_KEY or OPENAI_API_KEY");
 }
}