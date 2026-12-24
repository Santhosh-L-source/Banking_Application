package com.bankmind.rag.controller;
import com.bankmind.rag.service.DocumentService;import com.bankmind.rag.security.SecurityConfig;import org.junit.jupiter.api.Test;import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;import org.springframework.context.annotation.Import;import org.springframework.test.context.bean.override.mockito.MockitoBean;import org.springframework.beans.factory.annotation.Autowired;import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(DocumentController.class) @Import(SecurityConfig.class)
class DocumentControllerTest {
 @Autowired MockMvc mvc;@MockitoBean DocumentService service; @MockitoBean com.bankmind.rag.service.RetrievalService retrieval; @MockitoBean org.springframework.security.oauth2.jwt.JwtDecoder decoder; @MockitoBean com.bankmind.rag.config.RagProperties properties;
 @Test void deniesAnonymousManagement()throws Exception{mvc.perform(get("/api/rag/documents")).andExpect(status().isUnauthorized());}
 @Test void deniesClientManagement()throws Exception{mvc.perform(get("/api/rag/documents").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt().jwt(j->j.claim("role","CLIENT")))).andExpect(status().isForbidden());}
}