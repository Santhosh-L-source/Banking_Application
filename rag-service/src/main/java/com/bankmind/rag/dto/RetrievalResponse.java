package com.bankmind.rag.dto;
import java.util.*;
public record RetrievalResponse(List<Evidence> results,long elapsedMs,boolean insufficientKnowledge) {
 public record Evidence(UUID documentId,String documentName,String category,String chunkId,
  Integer page,String section,String content,double similarityScore,String version,
  String sourceReference,String effectiveDate) {}
}