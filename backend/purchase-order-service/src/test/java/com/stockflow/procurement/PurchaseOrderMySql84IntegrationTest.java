package com.stockflow.procurement;

import com.stockflow.procurement.dto.ProcurementDtos.CreatePurchaseOrderRequest;
import com.stockflow.procurement.dto.ProcurementDtos.PurchaseOrderItemRequest;
import com.stockflow.procurement.dto.ProcurementDtos.PurchaseOrderResponse;
import com.stockflow.procurement.service.PurchaseOrderService;
import com.stockflow.procurement.service.SequenceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class PurchaseOrderMySql84IntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("stockflow_po")
            .withUsername("stockflow_po")
            .withPassword("testpass");

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
    }

    @Autowired PurchaseOrderService poService;
    @Autowired SequenceService sequenceService;

    @Test
    void flywayMigrationsAndDecimalPrecisionWorkOnMySql84() {
        String poNum = sequenceService.nextNumber("PO", "PO");
        assertThat(poNum).startsWith("PO-");

        CreatePurchaseOrderRequest req = new CreatePurchaseOrderRequest(
                null, "sup-mysql", "wh-mysql", LocalDate.now(), null, "USD", "NET30", null, null,
                List.of(new PurchaseOrderItemRequest(
                        "prod-mysql", "EACH",
                        new BigDecimal("3.3333"),
                        new BigDecimal("19.9950"),
                        new BigDecimal("0.0825"),
                        BigDecimal.ZERO,
                        null
                ))
        );
        PurchaseOrderResponse created = poService.create(req, "MySQL Sup", "MySQL WH", Map.of(), "mysql-idem-1", "buyer-mysql");
        assertThat(created.totalAmount()).isPositive();
        assertThat(created.poNumber()).startsWith("PO-");
    }
}
