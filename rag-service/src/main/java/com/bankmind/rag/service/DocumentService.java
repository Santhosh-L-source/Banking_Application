package com.bankmind.rag.service;
import com.bankmind.rag.entity.*; import com.bankmind.rag.dto.*;
import com.bankmind.rag.repository.*;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*; import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus; import java.util.*; import java.time.*; import java.security.MessageDigest;
@Service public class DocumentService {
 private final DocumentRepository documents; private final VersionRepository versions;
 private final DocumentValidationService validation; private final PgVectorEmbeddingStore store;
 public DocumentService(DocumentRepository d,VersionRepository v,DocumentValidationService f,PgVectorEmbeddingStore s){documents=d;versions=v;validation=f;store=s;}
 @Transactional public DocumentView upload(String name,byte[] bytes,String category,String classification,String version,LocalDate date,UUID documentId){
  validation.validate(name,bytes);
  if(!Set.of("ACCOUNT","TRANSACTION","SUPPORT","FRAUD","FINANCIAL","SECURITY").contains(category)||!Set.of("PUBLIC","INTERNAL","RESTRICTED").contains(classification)||version==null||!version.matches("[A-Za-z0-9._-]{1,40}")||date==null)throw new IllegalArgumentException();
  String checksum;
  try{checksum=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}catch(Exception e){throw new IllegalStateException(e);}
  if(versions.existsByChecksum(checksum))throw new ResponseStatusException(HttpStatus.CONFLICT,"Identical content already uploaded");
  KnowledgeDocument d;
  if(documentId==null){d=new KnowledgeDocument();d.id=UUID.randomUUID();d.name=name;d.category=category;d.classification=classification;d.createdAt=Instant.now();documents.save(d);}
  else{d=documents.lock(documentId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Document not found"));
   if(!d.name.equals(name)||!d.category.equals(category)||!d.classification.equals(classification))throw new IllegalArgumentException("Version metadata must match document");
  }
  if(versions.existsByDocumentIdAndVersion(d.id,version))throw new ResponseStatusException(HttpStatus.CONFLICT,"Version already exists");
  DocumentVersion v=new DocumentVersion();v.id=UUID.randomUUID();v.documentId=d.id;v.version=version;v.checksum=checksum;v.status="PENDING";v.effectiveDate=date;v.uploadedAt=Instant.now();v.content=bytes;
  versions.saveAndFlush(v);return view(d.id);
 }
 @Transactional(readOnly=true) public DocumentView view(UUID id){var d=documents.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Document not found"));return DocumentView.of(d,versions.findByDocumentIdOrderByUploadedAtDesc(id));}
 @Transactional(readOnly=true) public Page<DocumentView> list(String search,String category,int page,int size){
  if(page<0||size<1||size>100||search.length()>180)throw new IllegalArgumentException();
  var result=documents.search(search,category,PageRequest.of(page,size,Sort.by("createdAt").descending()));
  // One bounded batch fetch, not one version query per document.
  var ids=result.getContent().stream().map(d->d.id).toList();
  var all=versions.findByDocumentIdIn(ids);
  return result.map(d->DocumentView.of(d,all.stream().filter(v->v.documentId.equals(d.id)).toList()));
 }
 @Transactional public DocumentView reindex(UUID id,UUID versionId){
  documents.lock(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Document not found"));
  var vs=versions.findByDocumentIdOrderByUploadedAtDesc(id);
  var v=vs.stream().filter(x->versionId==null||x.id.equals(versionId)).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Version not found"));
  if(v.status.equals("PROCESSING")||v.status.equals("PENDING"))throw new ResponseStatusException(HttpStatus.CONFLICT,"Ingestion already queued");
  v.active=false;v.status="PENDING";v.errorCode=null;v.generation=null;versions.saveAndFlush(v);return view(id);
 }
 @Transactional public void delete(UUID id){
  var d=documents.lock(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Document not found"));
  store.removeAll(metadataKey("documentId").isEqualTo(id.toString()));
  versions.deleteAll(versions.findByDocumentIdOrderByUploadedAtDesc(id));documents.delete(d);
 }
}