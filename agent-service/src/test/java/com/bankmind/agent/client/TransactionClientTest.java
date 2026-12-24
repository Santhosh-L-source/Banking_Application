package com.bankmind.agent.client;

import com.bankmind.agent.dto.TransactionResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class TransactionClientTest {

    private TransactionClient transactionClient;

    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {

        RestClient.Builder builder = RestClient.builder();

        server = MockRestServiceServer
                .bindTo(builder)
                .build();

        transactionClient =
                new TransactionClient(builder.build());

        ReflectionTestUtils.setField(
                transactionClient,
                "transactionUrl",
                "http://localhost:8083"
        );
    }

    @Test
    void shouldRetrieveTransactions() {

        server.expect(requestTo(
                        "http://localhost:8083/transactions/account/1"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer token"))
                .andRespond(withSuccess("""
                        [
                            {
                                "id": 1,
                                "accountId": 1,
                                "amount": 500,
                                "transactionType": "DEBIT",
                                "category": "FOOD",
                                "status": "SUCCESS",
                                "createdAt": "2026-12-21T10:00:00"
                            }
                        ]
                        """, MediaType.APPLICATION_JSON));

        List<TransactionResponse> result =
                transactionClient.getTransactions(1L, "token");

        assertNotNull(result);
        assertEquals(1, result.size());

        assertEquals(
                new BigDecimal("500"),
                result.get(0).amount()
        );

        server.verify();
    }

    @Test
    void shouldReturnEmptyTransactions() {

        server.expect(requestTo(
                        "http://localhost:8083/transactions/account/1"))
                .andRespond(
                        withSuccess("[]", MediaType.APPLICATION_JSON)
                );

        List<TransactionResponse> result =
                transactionClient.getTransactions(1L, "token");

        assertNotNull(result);
        assertTrue(result.isEmpty());

        server.verify();
    }

    @Test
    void shouldHandleUnavailableTransactionService() {

        server.expect(requestTo(
                        "http://localhost:8083/transactions/account/1"))
                .andRespond(withServerError());

        assertThrows(
                RestClientException.class,
                () -> transactionClient.getTransactions(1L, "token")
        );

        server.verify();
    }
}