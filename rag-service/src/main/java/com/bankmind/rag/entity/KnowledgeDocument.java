package com.bankmind.rag.entity;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="knowledge_document") public class KnowledgeDocument {
 @Id public UUID id; @Column(nullable=false,length=180) public String name;
 @Column(nullable=false,length=20) public String category;
 @Column(nullable=false,length=20) public String classification;
 @Column(nullable=false) public Instant createdAt; @Version public long revision;
}