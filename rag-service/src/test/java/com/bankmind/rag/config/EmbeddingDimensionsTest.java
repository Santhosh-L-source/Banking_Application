package com.bankmind.rag.config;
import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
class EmbeddingDimensionsTest {
 @Test void rejectsInvalidDimensions(){assertThrows(IllegalArgumentException.class,()->new EmbeddingConfig().embeddingModel(new RagProperties("x".repeat(32),"x".repeat(32),"local","wrong",768,"","",500,100,1000,100000,1000,5,0,true,false,".")));}
 @Test void rejectsOverlapEqualToChunk(){assertThrows(IllegalArgumentException.class,()->new RagProperties("x".repeat(32),"x".repeat(32),"local","all-MiniLM-L6-v2",384,"","",500,500,1000,100000,1000,5,0,true,false,"."));}
}