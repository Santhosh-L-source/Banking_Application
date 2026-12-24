package com.bankmind.rag.service;
import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
class RetrievalPolicyTest {
 @Test void removesEmailFromEmbeddingQuery(){assertFalse(KnowledgeSafety.sanitizeQuery("account policy for person@example.com").contains("@"));}
 @Test void masksAmounts(){assertFalse(KnowledgeSafety.sanitizeQuery("balance is 12500").contains("12500"));}
 @Test void rejectsJwt(){assertThrows(IllegalArgumentException.class,()->KnowledgeSafety.validate("token eyJabcdefghijklmnop.abcdefghijklmnop.abcdefghijklmnop"));}
}