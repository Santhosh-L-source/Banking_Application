package com.bankmind.rag.dto;
import com.bankmind.rag.entity.*; import java.time.*; import java.util.*;
public record DocumentView(UUID id,String name,String category,String classification,Instant createdAt,List<Version> versions) {
 public record Version(UUID id,String version,String status,boolean active,LocalDate effectiveDate,Instant uploadedAt,int chunkCount,String errorCode) {}
 public static DocumentView of(KnowledgeDocument d,List<DocumentVersion> versions) {
  return new DocumentView(d.id,d.name,d.category,d.classification,d.createdAt,versions.stream().map(v->new Version(v.id,v.version,v.status,v.active,v.effectiveDate,v.uploadedAt,v.chunkCount,v.errorCode)).toList());
 }
}