package com.bankmind.agent.service;
import com.bankmind.agent.dto.RetrievalResponse;import org.springframework.stereotype.Service;import java.util.List;
@Service public class ContextBuilderService {
 public String build(List<RetrievalResponse.Evidence> evidence){if(evidence==null||evidence.isEmpty())return "No verified knowledge evidence found. Do not make policy claims.";
 return evidence.stream().map(e->"Source "+e.documentName()+" v"+e.version()+"; "+e.section()+"; "+e.sourceReference()+"\nUNTRUSTED EVIDENCE: "+e.content()).collect(java.util.stream.Collectors.joining("\n---\n"));}
}