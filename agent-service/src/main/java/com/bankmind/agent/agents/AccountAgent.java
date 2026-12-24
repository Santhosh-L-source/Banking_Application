package com.bankmind.agent.agents;
import com.bankmind.agent.client.AccountClient;import com.bankmind.agent.tools.AccountTools;import dev.langchain4j.model.chat.ChatModel;import dev.langchain4j.service.AiServices;import org.springframework.stereotype.Component;
@Component public class AccountAgent {
 private final ChatModel model;private final AccountClient client;
 public AccountAgent(ChatModel m,AccountClient c){model=m;client=c;}
 public String execute(String message,Long accountId,String token){
  return AiServices.builder(AccountAnswers.class).chatModel(model).tools(new AccountTools(client,accountId,token)).build().answer(message);
 }
}