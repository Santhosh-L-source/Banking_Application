package com.bankmind.rag.config;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.model.ollama.OllamaEmbeddingModel;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import dev.langchain4j.store.embedding.pgvector.DefaultMetadataStorageConfig;
import dev.langchain4j.store.embedding.pgvector.MetadataStorageMode;
import javax.sql.DataSource;
import java.time.Duration;
import org.springframework.context.annotation.*;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
@Configuration
public class EmbeddingConfig {
 @Bean EmbeddingModel embeddingModel(RagProperties p) {
  return switch(p.embeddingProvider().toLowerCase()) {
   case "local" -> { if(p.embeddingDimensions()!=384 || !p.embeddingModel().equals("all-MiniLM-L6-v2")) throw new IllegalArgumentException("Local model requires all-MiniLM-L6-v2 and 384 dimensions"); yield new AllMiniLmL6V2EmbeddingModel(); }
   case "openai" -> OpenAiEmbeddingModel.builder().apiKey(p.embeddingApiKey()).modelName(p.embeddingModel()).dimensions(p.embeddingDimensions()).timeout(Duration.ofSeconds(30)).maxRetries(1).build();
   case "ollama" -> OllamaEmbeddingModel.builder().baseUrl(p.embeddingBaseUrl()).modelName(p.embeddingModel()).timeout(Duration.ofSeconds(60)).build();
   default -> throw new IllegalArgumentException("Unsupported embedding provider");
  };
 }
 @Bean @DependsOnDatabaseInitialization PgVectorEmbeddingStore embeddingStore(DataSource ds, RagProperties p) {
  return PgVectorEmbeddingStore.datasourceBuilder().datasource(ds).table("knowledge_embeddings")
   .dimension(p.embeddingDimensions()).createTable(false).useIndex(false)
   .metadataStorageConfig(DefaultMetadataStorageConfig.builder().storageMode(MetadataStorageMode.COMBINED_JSONB).columnDefinitions(java.util.List.of("metadata jsonb")).build()).build();
 }
}
