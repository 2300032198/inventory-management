package com.stockflow.notification;

import com.stockflow.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class NotificationMySql84IntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("stockflow_notification")
            .withUsername("stockflow_notification")
            .withPassword("testpass");

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
    }

    @Autowired NotificationService notificationService;

    @Test
    void flywayV1AndV2AndInboxDeduplicationWorkOnMySql84() {
        String eventJson = """
                {
                  "eventId": "evt-mysql-1",
                  "eventType": "PurchaseOrderSubmitted",
                  "eventVersion": 1,
                  "aggregateId": "po-mysql",
                  "actorId": "buyer-1",
                  "payload": { "poNumber": "PO-MYSQL-1" }
                }
                """;
        assertThat(notificationService.processEvent("stockflow.procurement.events.v1", eventJson)).isTrue();
        assertThat(notificationService.processEvent("stockflow.procurement.events.v1", eventJson)).isFalse();
    }
}
