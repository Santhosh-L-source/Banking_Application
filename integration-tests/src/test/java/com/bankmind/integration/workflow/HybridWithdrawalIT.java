package com.bankmind.integration.workflow;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import java.math.BigDecimal;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

/** Runs only against an explicitly declared isolated system with a live chat provider. */
class HybridWithdrawalIT {
    @BeforeAll
    static void configureIsolatedSystem() {
        Assumptions.assumeTrue("true".equalsIgnoreCase(System.getenv("BANKMIND_E2E_DATABASE_ISOLATED")),
                "Requires disposable, isolated service databases");
        Assumptions.assumeTrue("true".equalsIgnoreCase(System.getenv("BANKMIND_LIVE_LLM_ENABLED")),
                "Requires explicit live LLM opt-in");
        String gateway = System.getenv("BANKMIND_GATEWAY_URL");
        Assumptions.assumeTrue(gateway != null && !gateway.isBlank(), "Set BANKMIND_GATEWAY_URL");
        RestAssured.baseURI = gateway;
    }

    @Test void authenticatedHybridAssessmentDoesNotDebitTheAccount() {
        String email = "bankmind-e2e-" + UUID.randomUUID() + "@example.invalid";
        String password = "TestOnly-" + UUID.randomUUID() + "-aA9!";

        Response registration = given().contentType("application/json").body("""
                {"name":"BankMind Integration Test","emailId":"%s","password":"%s","confirmPassword":"%s","role":"CLIENT"}
                """.formatted(email, password, password)).post("/api/signup");
        registration.then().statusCode(200);
        String jwt = registration.jsonPath().getString("token");
        Long userId = registration.jsonPath().getLong("id");
        assertNotNull(jwt);
        assertNotNull(userId);

        Response account = given().contentType("application/json").body("""
                {"userId":%d,"accountType":"SAVINGS"}
                """.formatted(userId)).post("/accounts");
        account.then().statusCode(201);
        Long accountId = account.jsonPath().getLong("id");
        assertNotNull(accountId);

        given().queryParam("amount", 12000).post("/accounts/{accountId}/credit", accountId).then().statusCode(200);
        BigDecimal balanceBefore = new BigDecimal(given().get("/accounts/{accountId}/balance", accountId).asString());
        assertEquals(new BigDecimal("12000"), balanceBefore);

        Response answer = given().auth().oauth2(jwt).contentType("application/json")
                .body("{\"accountId\":" + accountId + ",\"message\":\"Can I withdraw 10000 INR without violating the minimum balance policy?\"}")
                .post("/api/agent/chat");
        answer.then().statusCode(200);
        assertEquals("HYBRID", answer.jsonPath().getString("executionMode"));
        assertTrue(answer.jsonPath().getList("sources").size() > 0);
        assertTrue(answer.jsonPath().getString("response").contains("2,000"));

        BigDecimal balanceAfter = new BigDecimal(given().get("/accounts/{accountId}/balance", accountId).asString());
        assertEquals(balanceBefore, balanceAfter, "The assistant must not perform the suggested withdrawal");
    }
}
