package com.bankmind.rag.service;
import org.junit.jupiter.api.Test; import static org.junit.jupiter.api.Assertions.*;
class DocumentValidationServiceTest {
 private final DocumentValidationService s=new DocumentValidationService(1024);
 @Test void acceptsMarkdown(){assertEquals("policy.md",s.validate("policy.md","Policy".getBytes()));}
 @Test void rejectsEmpty(){assertThrows(IllegalArgumentException.class,()->s.validate("x.txt",new byte[0]));}
 @Test void rejectsExecutable(){assertThrows(IllegalArgumentException.class,()->s.validate("x.exe","MZ".getBytes()));}
 @Test void rejectsTraversal(){assertThrows(IllegalArgumentException.class,()->s.validate("../x.md","text".getBytes()));}
 @Test void rejectsOversize(){assertThrows(IllegalArgumentException.class,()->s.validate("x.txt",new byte[1025]));}
 @Test void rejectsDisguisedPdf(){assertThrows(IllegalArgumentException.class,()->s.validate("x.pdf","text".getBytes()));}
}