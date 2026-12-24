package com.bankmind.agent.service;
import com.bankmind.agent.client.RagClient;import com.bankmind.agent.dto.*;import org.springframework.beans.factory.annotation.Value;import org.springframework.stereotype.Service;import java.util.*;
@Service public class KnowledgeRetrievalService {
 private final RagClient client;private final String key;private final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(getClass());
 public KnowledgeRetrievalService(RagClient c,@Value("${RAG_SERVICE_TOKEN:}")String k){client=c;key=k;}
 public List<RetrievalResponse.Evidence> retrieve(String query,List<String> categories){return retrieve(query,categories,null);}
 public List<RetrievalResponse.Evidence> retrieve(String query,List<String> categories,String token){
  if(key.length()<32||token==null||token.isBlank())return List.of();
  try{var response=client.retrieve(new RetrievalRequest(query,categories,5,0.0,null,null),key,"Bearer "+token);return response==null||response.results()==null?List.of():response.results();}
  catch(RuntimeException e){log.warn("Knowledge retrieval unavailable: {}",e.getClass().getSimpleName());return List.of();}
 }
}