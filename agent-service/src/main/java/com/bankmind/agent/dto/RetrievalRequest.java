package com.bankmind.agent.dto;
import java.util.List;import java.util.UUID;
public record RetrievalRequest(String query,List<String> categories,Integer topK,Double minimumScore,String version,UUID documentId){}