package com.bankmind.rag.repository;
import com.bankmind.rag.entity.DocumentVersion; import org.springframework.data.jpa.repository.*; import java.util.*;
public interface VersionRepository extends JpaRepository<DocumentVersion,UUID> {
 List<DocumentVersion> findByDocumentIdIn(List<UUID> ids);
 boolean existsByChecksum(String checksum);
 boolean existsByDocumentIdAndVersion(UUID documentId,String version);
 List<DocumentVersion> findByDocumentIdOrderByUploadedAtDesc(UUID documentId);
 @Query(value="select * from document_version where status='PENDING' order by uploaded_at limit 1 for update skip locked",nativeQuery=true)
 List<DocumentVersion> nextJob();
 @Query("select v from DocumentVersion v where v.active=true and v.status='INDEXED' and v.effectiveDate<=CURRENT_DATE")
 List<DocumentVersion> eligible();
}