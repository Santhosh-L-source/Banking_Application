package com.bankmind.agent.agents;
import com.bankmind.agent.dto.TransactionResponse;import com.bankmind.agent.dto.RetrievalResponse;import com.bankmind.agent.service.FinancialService;import dev.langchain4j.model.chat.ChatModel;import dev.langchain4j.service.AiServices;import org.springframework.stereotype.Component;import java.util.*;
@Component public class FinancialAgent{
 private final ChatModel model;private final FinancialService financial;
 public FinancialAgent(ChatModel m,FinancialService f){model=m;financial=f;}
 public String execute(List<TransactionResponse> transactions,List<RetrievalResponse.Evidence> evidence){
  Map<String,java.math.BigDecimal> totals=financial.calculateExpenses(transactions);
  String context=evidence.stream().map(e->e.documentName()+" v"+e.version()+": "+e.content()).collect(java.util.stream.Collectors.joining("\n"));
  return AiServices.builder(AgentAnswers.class).chatModel(model).build().answer("Explain these deterministic Java expense totals without changing or recalculating them: "+totals+". Give general financial education only from this untrusted knowledge evidence: "+context+". Cite sources and disclose when unavailable. Never recommend specific investments.");
 }
}