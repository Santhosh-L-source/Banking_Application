package com.bankmind.rag.dto;
import jakarta.validation.constraints.*; import java.util.*;
public record RetrievalRequest(@NotBlank @Size(max=1000) String query,
 @Size(max=6) List<@Pattern(regexp="ACCOUNT|TRANSACTION|SUPPORT|FRAUD|FINANCIAL|SECURITY") String> categories,
 @Min(1) @Max(20) Integer topK, @DecimalMin("0") @DecimalMax("1") Double minimumScore,
 @Size(max=40) String version, UUID documentId) {}