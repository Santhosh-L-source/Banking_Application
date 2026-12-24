package com.bankmind.agent.client;

import com.bankmind.agent.dto.AccountResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class AccountClientTest {

    private AccountClient accountClient;

    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {

        RestClient.Builder builder = RestClient.builder();

        server = MockRestServiceServer
                .bindTo(builder)
                .build();

        accountClient = new AccountClient(builder.build());

        ReflectionTestUtils.setField(
                accountClient,
                "accountUrl",
                "http://localhost:8082"
        );
    }

    @Test
    void shouldRetrieveAccount() {

        server.expect(
                        requestTo("http://localhost:8082/accounts/1"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer token"))
                .andRespond(withSuccess("""
                        {
                            "id": 1,
                            "userId": 101,
                            "accountNumber": "1234567890",
                            "accountType": "SAVINGS",
                            "balance": 25000,
                            "status": "ACTIVE"
                        }
                        """, MediaType.APPLICATION_JSON));

        AccountResponse response =
                accountClient.getAccount(1L, "token");

        assertNotNull(response);

        assertEquals(
                new BigDecimal("25000"),
                response.balance()
        );

        assertEquals(101L, response.userId());

        server.verify();
    }

    @Test
    void shouldHandleAccountNotFound() {

        server.expect(
                        requestTo("http://localhost:8082/accounts/99"))
                .andRespond(withResourceNotFound());

        assertThrows(
                RestClientException.class,
                () -> accountClient.getAccount(99L, "token")
        );

        server.verify();
    }
}