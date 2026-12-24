package com.bankmind.agent.service;
import com.bankmind.agent.client.RagClient;import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
class KnowledgeRetrievalServiceTest {
 @Test void failsClosedWithoutServiceAuthentication(){var c=mock(RagClient.class);var s=new KnowledgeRetrievalService(c,"");assertTrue(s.retrieve("policy",java.util.List.of("SUPPORT"),"token").isEmpty());verifyNoInteractions(c);}
}