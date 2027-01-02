package com.bankmind.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.data.redis.url=redis://localhost:6379"
})
class ApiGatewayApplicationTests {

    @Test
    void contextLoads() {
    }
}
