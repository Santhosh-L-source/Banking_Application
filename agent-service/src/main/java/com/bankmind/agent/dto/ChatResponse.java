package com.bankmind.agent.dto;
import java.util.List;
public record ChatResponse(String response,List<String> agentsUsed,String executionMode,List<SourceReference> sources) {
 public ChatResponse(String response,List<String> agentsUsed){this(response,agentsUsed,"TOOL_CALLING",List.of());}
}