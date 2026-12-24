package com.bankmind.rag.config;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.*;
@ConfigurationProperties("rag") @Validated
public record RagProperties(
 @NotBlank String jwtSecret, @NotBlank @Size(min=32) String serviceToken,
 @NotBlank String embeddingProvider, @NotBlank String embeddingModel,
 @Min(1) @Max(4096) int embeddingDimensions, String embeddingBaseUrl, String embeddingApiKey,
 @Min(100) @Max(2000) int chunkSize, @Min(0) int chunkOverlap,
 @Min(1) long maxBytes, @Min(1) int maxCharacters, @Min(1) int maxChunks,
 @Min(1) @Max(20) int topK, @DecimalMin("0") @DecimalMax("1") double minimumScore,
 boolean workerEnabled, boolean seedEnabled, String seedPath) {
 public RagProperties { if(chunkOverlap >= chunkSize) throw new IllegalArgumentException("Chunk overlap must be smaller than chunk size"); }
}
