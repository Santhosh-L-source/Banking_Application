package com.bankmind.agent.agents;
import com.bankmind.agent.workflow.AgentType;import org.springframework.stereotype.Component;import java.util.*;
@Component public class SupervisorAgent {
 public List<AgentType> identifyAgents(String message){
  String m=message.toLowerCase(Locale.ROOT);EnumSet<AgentType> result=EnumSet.noneOf(AgentType.class);
  if(m.matches("(?s).*(balance|account status|account detail|account number).*"))result.add(AgentType.ACCOUNT);
  if(m.matches("(?s).*(transaction|transfer|withdraw|deposit|payment|refund).*"))result.add(AgentType.TRANSACTION);
  if(m.matches("(?s).*(fraud|suspicious|scam|security breach).*"))result.add(AgentType.FRAUD);
  if(m.matches("(?s).*(spend|expense|budget|saving|savings|income).*"))result.add(AgentType.FINANCIAL);
  if(m.matches("(?s).*(policy|minimum balance|eligib|fee|charge|faq|support|kyc|password|how can|what is|without violating).*"))result.add(AgentType.SUPPORT);
  if(result.isEmpty())result.add(AgentType.SUPPORT);
  return List.copyOf(result);
 }
}