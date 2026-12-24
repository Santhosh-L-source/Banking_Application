package com.bankmind.agent.tools;
import com.bankmind.agent.service.KnowledgeRetrievalService;import dev.langchain4j.agent.tool.Tool;import java.util.List;
public class RagTools {
 private final KnowledgeRetrievalService service;private final String token;
 public RagTools(KnowledgeRetrievalService s,String t){service=s;token=t;}
 @Tool("Retrieve published banking demonstration policies and return their source citations. Never return customer private data.")
 public List<String> retrieveBankingKnowledge(String query){return service.retrieve(query,List.of("SUPPORT","ACCOUNT","TRANSACTION","SECURITY","FRAUD","FINANCIAL"),token).stream().map(e->e.documentName()+" v"+e.version()+" | "+e.section()+" | "+e.content()).toList();}
}