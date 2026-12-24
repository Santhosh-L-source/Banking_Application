package com.bankmind.agent.client;
import feign.Request;import feign.Retryer;import org.springframework.context.annotation.Bean;import java.util.concurrent.TimeUnit;
public class RagFeignConfig {
 @Bean Request.Options ragOptions(){return new Request.Options(2,TimeUnit.SECONDS,4,TimeUnit.SECONDS,true);}
 @Bean Retryer ragRetryer(){return new Retryer.Default(100,200,2);}
}
