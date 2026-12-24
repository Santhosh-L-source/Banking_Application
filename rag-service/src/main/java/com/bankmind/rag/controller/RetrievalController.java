package com.bankmind.rag.controller;
import com.bankmind.rag.dto.*;import com.bankmind.rag.service.RetrievalService;import com.bankmind.rag.config.RagProperties;
import org.springframework.web.bind.annotation.*;import org.springframework.web.server.ResponseStatusException;import org.springframework.http.HttpStatus;import org.springframework.security.oauth2.jwt.Jwt;import org.springframework.security.core.annotation.AuthenticationPrincipal;import jakarta.validation.Valid;
@RestController @RequestMapping("/internal/rag")public class RetrievalController{
 private final RetrievalService service;private final RagProperties properties;public RetrievalController(RetrievalService s,RagProperties p){service=s;properties=p;}
 @PostMapping("/retrieve")public RetrievalResponse retrieve(@Valid @RequestBody RetrievalRequest request,@RequestHeader("X-Rag-Service-Key")String key,@AuthenticationPrincipal Jwt jwt){
 if(!java.security.MessageDigest.isEqual(properties.serviceToken().getBytes(java.nio.charset.StandardCharsets.UTF_8),key.getBytes(java.nio.charset.StandardCharsets.UTF_8)))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
 if(jwt==null||jwt.getClaim("userId")==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
 return service.retrieve(request);
}}
