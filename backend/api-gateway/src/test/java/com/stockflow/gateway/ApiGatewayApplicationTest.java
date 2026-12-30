package com.stockflow.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "eureka.client.enabled=false",
        "stockflow.gateway.jwt.secret=dGVzdC1vbmx5LWp3dC1zaWduaW5nLWtleS1mb3Itc3RvY2tmbG93LW0xLXVuaXQtaW50ZWdyYXRpb24tdGVzdHM=",
        "stockflow.gateway.jwt.issuer=stockflow-auth",
        "management.health.redis.enabled=false",
        "management.server.port=0"
})
class ApiGatewayApplicationTest {

    @Autowired
    private WebTestClient webTestClient;

    @LocalManagementPort
    private int managementPort;

    @Test
    void healthEndpointIsOnInternalManagementPortAndPrometheusIsBlockedPublicly() {
        WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + managementPort)
                .build()
                .get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");

        webTestClient.get()
                .uri("/actuator/prometheus")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().exists("X-Correlation-Id")
                .expectHeader().valueEquals("X-Content-Type-Options", "nosniff")
                .expectHeader().valueEquals("X-Frame-Options", "DENY");
    }

    @Test
    void protectedRouteReturnsConsistent401Json() {
        webTestClient.get()
                .uri("/api/v1/auth/me")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().exists("X-Correlation-Id")
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.code").isEqualTo("AUTH_MISSING_TOKEN")
                .jsonPath("$.path").isEqualTo("/api/v1/auth/me");
    }
}
