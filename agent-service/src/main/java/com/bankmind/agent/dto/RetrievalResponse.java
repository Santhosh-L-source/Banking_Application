package com.bankmind.agent.dto;
import java.util.List;import java.util.UUID;
public record RetrievalResponse(List<Evidence> results,long elapsedMs,boolean insufficientKnowledge){
 public record Evidence(UUID documentId,String documentName,String category,String chunkId,Integer page,String section,String content,double similarityScore,String version,String sourceReference,String effectiveDate){}
}