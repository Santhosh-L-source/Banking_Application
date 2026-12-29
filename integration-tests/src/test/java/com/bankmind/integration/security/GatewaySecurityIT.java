package com.bankmind.integration.security;

import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

class GatewaySecurityIT {
    @BeforeAll
    static void configureGateway() {
        String url = System.getenv("BANKMIND_GATEWAY_URL");
        Assumptions.assumeTrue(url != null && !url.isBlank(), "Set BANKMIND_GATEWAY_URL to a running isolated test system");
        RestAssured.baseURI = url;
    }

    @Test void anonymousAgentChatIsRejected() {
        given().contentType("application/json").body("{}").when().post("/api/agent/chat").then().statusCode(401);
    }

    @Test void anonymousKnowledgeManagementIsRejected() {
        given().when().get("/api/rag/documents").then().statusCode(401);
    }

    @Test void internalRetrievalIsNotRoutedByThePublicGateway() {
        given().contentType("application/json").body("{}").when().post("/internal/rag/retrieve").then().statusCode(404);
    }
}
