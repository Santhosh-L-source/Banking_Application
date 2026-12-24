package com.bankmind.rag.service;
import com.bankmind.rag.config.RagProperties;import com.bankmind.rag.dto.*;import dev.langchain4j.store.embedding.*;import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;import dev.langchain4j.model.embedding.EmbeddingModel;import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;import org.springframework.stereotype.Service;import org.springframework.jdbc.core.JdbcTemplate;import java.util.*;import java.time.*;
@Service public class RetrievalService {
 private final EmbeddingModel model;private final PgVectorEmbeddingStore store;private final RagProperties properties;private final JdbcTemplate jdbc;
 public RetrievalService(EmbeddingModel m,PgVectorEmbeddingStore s,com.bankmind.rag.repository.VersionRepository v,RagProperties p,JdbcTemplate j){model=m;store=s;properties=p;jdbc=j;}
 private record Eligible(UUID id,UUID documentId,String name,String category,String version,LocalDate effectiveDate){}
 public RetrievalResponse retrieve(RetrievalRequest request){
  long start=System.nanoTime();String query=KnowledgeSafety.sanitizeQuery(request.query());
  if(query.isBlank())return result(List.of(),start);
  var sql=new StringBuilder("select v.id,v.document_id,d.name,d.category,v.version,v.effective_date from document_version v join knowledge_document d on d.id=v.document_id where v.active=true and v.status='INDEXED' and v.effective_date<=current_date and d.classification='PUBLIC'");
  var args=new ArrayList<Object>();if(request.categories()!=null&&!request.categories().isEmpty()){sql.append(" and d.category in (").append(String.join(",",Collections.nCopies(request.categories().size(),"?"))).append(")");args.addAll(request.categories());}
  if(request.version()!=null){sql.append(" and v.version=?");args.add(request.version());}
  if(request.documentId()!=null){sql.append(" and d.id=?");args.add(request.documentId());}
  sql.append(" order by v.uploaded_at desc limit 10000");
  var eligible=jdbc.query(sql.toString(),(rs,n)->new Eligible(rs.getObject("id",UUID.class),rs.getObject("document_id",UUID.class),rs.getString("name"),rs.getString("category"),rs.getString("version"),rs.getDate("effective_date").toLocalDate()),args.toArray());
  if(eligible.isEmpty())return result(List.of(),start);
  var ids=eligible.stream().map(e->e.id.toString()).toList();var byId=new HashMap<String,Eligible>();eligible.forEach(e->byId.put(e.id.toString(),e));
  var found=store.search(EmbeddingSearchRequest.builder().queryEmbedding(model.embed(query).content()).maxResults(request.topK()==null?properties.topK():request.topK()).minScore(request.minimumScore()==null?properties.minimumScore():request.minimumScore()).filter(metadataKey("versionId").isIn(ids)).build());
  var evidence=found.matches().stream().filter(m->{String id=m.embedded().metadata().getString("versionId");return id!=null&&byId.containsKey(id);}).map(m->{var e=byId.get(m.embedded().metadata().getString("versionId"));var meta=m.embedded().metadata();return new RetrievalResponse.Evidence(e.documentId,e.name,e.category,meta.getString("chunkId"),meta.getInteger("page"),meta.getString("section"),m.embedded().text(),m.score(),e.version,meta.getString("sourceReference"),e.effectiveDate.toString());}).toList();
  return result(evidence,start);
 }
 private RetrievalResponse result(List<RetrievalResponse.Evidence> results,long start){long ms=(System.nanoTime()-start)/1_000_000;jdbc.update("insert into retrieval_audit(id,occurred_at,result_count,elapsed_ms,outcome) values (?,?,?,?,?)",UUID.randomUUID(),OffsetDateTime.now(),results.size(),ms,results.isEmpty()?"EMPTY":"SUCCESS");return new RetrievalResponse(results,ms,results.isEmpty());}
}