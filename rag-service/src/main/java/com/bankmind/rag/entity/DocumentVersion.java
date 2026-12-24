package com.bankmind.rag.entity;
import jakarta.persistence.*; import java.time.*; import java.util.UUID;
@Entity @Table(name="document_version") public class DocumentVersion {
 @Id public UUID id; @Column(nullable=false) public UUID documentId;
 @Column(nullable=false,length=40) public String version;
 @Column(nullable=false,length=64,unique=true) public String checksum;
 @Column(nullable=false,length=20) public String status;
 public boolean active; public LocalDate effectiveDate; public Instant uploadedAt;
 public Instant startedAt; public UUID generation;
 @Column(nullable=false,columnDefinition="bytea") public byte[] content;
 public int chunkCount; @Column(length=80) public String errorCode; @Version public long revision;
}