package com.bankmind.agent.client;
import com.bankmind.agent.dto.*;import org.springframework.cloud.openfeign.FeignClient;import org.springframework.web.bind.annotation.*;import org.springframework.http.MediaType;import java.util.*;
@FeignClient(name="rag-service",configuration=RagFeignConfig.class)
public interface RagClient {
 @PostMapping(value="/internal/rag/retrieve",consumes=MediaType.APPLICATION_JSON_VALUE)
 RetrievalResponse retrieve(@RequestBody RetrievalRequest request,@RequestHeader("X-Rag-Service-Key")String serviceKey,@RequestHeader("Authorization")String authorization);
}