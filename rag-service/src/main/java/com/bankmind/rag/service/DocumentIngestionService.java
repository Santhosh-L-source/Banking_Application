package com.bankmind.rag.service;
import com.bankmind.rag.config.RagProperties; import com.bankmind.rag.entity.*; import com.bankmind.rag.repository.*;
import dev.langchain4j.model.embedding.EmbeddingModel; import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;
import org.springframework.stereotype.Service; import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate; import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.*; import java.time.*;
@Service public class DocumentIngestionService {
 private final DocumentRepository documents;private final VersionRepository versions;private final DocumentParsingService parser;
 private final EmbeddingModel model;private final PgVectorEmbeddingStore store;private final RagProperties p;private final TransactionTemplate tx;private final JdbcTemplate jdbc;
 public DocumentIngestionService(DocumentRepository d,VersionRepository v,DocumentParsingService parser,EmbeddingModel model,PgVectorEmbeddingStore store,RagProperties p,PlatformTransactionManager tm,JdbcTemplate jdbc){
  documents=d;versions=v;this.parser=parser;this.model=model;this.store=store;this.p=p;tx=new TransactionTemplate(tm);this.jdbc=jdbc;
 }
 @Scheduled(fixedDelayString="${rag.worker-delay-ms:2000}") public void tick(){
  if(!p.workerEnabled())return;
  // Jobs survive process restart. Expired claims fail closed and can be explicitly retried.
  jdbc.update("update document_version set status='FAILED',active=false,error_code='WORKER_INTERRUPTED' where status='PROCESSING' and started_at < now()-interval '15 minutes'");
  DocumentVersion job=tx.execute(s->{var jobs=versions.nextJob();if(jobs.isEmpty())return null;var v=jobs.getFirst();v.status="PROCESSING";v.startedAt=Instant.now();v.generation=UUID.randomUUID();versions.saveAndFlush(v);return v;});
  if(job!=null)process(job);
 }
 public void process(DocumentVersion job){
  UUID generation=job.generation;
  try{
   var doc=documents.findById(job.documentId).orElseThrow();
   var chunks=parser.parse(doc.name,job.content);
   for(int start=0;start<chunks.size();start+=16){
    var batch=chunks.subList(start,Math.min(start+16,chunks.size()));
    List<String> ids=new ArrayList<>();
    for(var chunk:batch){
     String id=UUID.randomUUID().toString();ids.add(id);
     chunk.metadata().put("documentId",doc.id.toString()).put("documentName",doc.name).put("category",doc.category)
      .put("classification",doc.classification).put("versionId",job.id.toString()).put("generation",generation.toString())
      .put("version",job.version).put("chunkId",id).put("effectiveDate",job.effectiveDate.toString())
      .put("uploadedAt",job.uploadedAt.toString()).put("sourceReference",doc.name+"#"+id);
    }
    var embeddings=model.embedAll(batch).content();
    if(embeddings.size()!=batch.size()||embeddings.stream().anyMatch(e->e.dimension()!=p.embeddingDimensions()))throw new IllegalStateException("Dimension mismatch");
    store.addAll(ids,embeddings,batch);
   }
   boolean published=Boolean.TRUE.equals(tx.execute(s->{
    if(documents.lock(job.documentId).isEmpty())return false;
    var current=versions.findById(job.id).orElse(null);
    if(current==null||!"PROCESSING".equals(current.status)||!generation.equals(current.generation))return false;
    var old=versions.findByDocumentIdOrderByUploadedAtDesc(job.documentId);
    old.forEach(v->v.active=false);versions.saveAllAndFlush(old);
    current.active=true;current.status="INDEXED";current.chunkCount=chunks.size();current.errorCode=null;versions.saveAndFlush(current);return true;
   }));
   if(!published)store.removeAll(metadataKey("generation").isEqualTo(generation.toString()));
  }catch(Exception failure){
   tx.executeWithoutResult(s->{versions.findById(job.id).ifPresent(v->{if(generation.equals(v.generation)){v.status="FAILED";v.active=false;v.errorCode="INDEXING_FAILED";versions.save(v);}});});
   try{store.removeAll(metadataKey("generation").isEqualTo(generation.toString()));}catch(Exception ignored){/* Inactive generations are never retrievable. */}
  }
 }
}