package com.stockflow.procurement;

import com.stockflow.procurement.dto.ProcurementDtos.ApprovalActionRequest;
import com.stockflow.procurement.dto.ProcurementDtos.CreatePurchaseOrderRequest;
import com.stockflow.procurement.dto.ProcurementDtos.PurchaseOrderItemRequest;
import com.stockflow.procurement.dto.ProcurementDtos.PurchaseOrderResponse;
import com.stockflow.procurement.service.PurchaseOrderService;
import com.stockflow.procurement.service.SequenceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ProcurementConcurrencyTest {

    @Autowired SequenceService sequenceService;
    @Autowired PurchaseOrderService poService;

    @Test
    void concurrentSequenceGenerationProducesUniqueNumbers() throws Exception {
        // Pre-seed the sequence row (mirrors Flyway V1 seeding for PR/PO/GRN)
        sequenceService.nextNumber("PO_CONC_TEST", "POT");
        int threads = 8;
        int perThread = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        Set<String> generated = ConcurrentHashMap.newKeySet();
        List<Future<?>> futures = new ArrayList<>();

        for (int t = 0; t < threads; t++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                for (int i = 0; i < perThread; i++) {
                    generated.add(sequenceService.nextNumber("PO_CONC_TEST", "POT"));
                }
                return null;
            }));
        }
        ready.await();
        go.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertThat(generated).hasSize(threads * perThread);
    }

    @Test
    void concurrentApprovalAllowsExactlyOneWinner() throws Exception {
        CreatePurchaseOrderRequest req = new CreatePurchaseOrderRequest(
                null, "sup-conc", "wh-conc", LocalDate.now(), null, "USD", "NET30", null, null,
                List.of(new PurchaseOrderItemRequest("prod-1", "EACH", BigDecimal.TEN, BigDecimal.valueOf(5), BigDecimal.ZERO, BigDecimal.ZERO, null))
        );
        PurchaseOrderResponse created = poService.create(req, "Sup", "WH", Map.of(), null, "buyer-conc");
        poService.submit(created.id(), "buyer-conc");

        int threads = 5;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger failures = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final String approver = "mgr-" + i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                try {
                    poService.approve(created.id(), new ApprovalActionRequest("ok", null), approver);
                    successes.incrementAndGet();
                } catch (Exception ex) {
                    failures.incrementAndGet();
                }
                return null;
            }));
        }
        ready.await();
        go.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertThat(successes.get()).isEqualTo(1);
        assertThat(failures.get()).isEqualTo(threads - 1);
    }
}
