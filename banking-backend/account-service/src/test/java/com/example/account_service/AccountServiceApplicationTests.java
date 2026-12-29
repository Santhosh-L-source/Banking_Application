package com.example.account_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"eureka.client.enabled=false", "account.internal.service-key=test-only-account-service-key-32-chars"})
class AccountServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
