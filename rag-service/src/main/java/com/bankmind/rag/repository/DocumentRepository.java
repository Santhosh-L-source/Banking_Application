package com.bankmind.rag.repository;
import com.bankmind.rag.entity.KnowledgeDocument; import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param; import org.springframework.data.domain.*;
import jakarta.persistence.LockModeType; import java.util.*;
public interface DocumentRepository extends JpaRepository<KnowledgeDocument,UUID> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select d from KnowledgeDocument d where d.id=:id")
 Optional<KnowledgeDocument> lock(@Param("id") UUID id);
 @Query("select d from KnowledgeDocument d where lower(d.name) like lower(concat('%',:search,'%')) and (:category='' or d.category=:category)")
 Page<KnowledgeDocument> search(@Param("search") String search,@Param("category") String category,Pageable page);
}