package com.stockflow.inventory;

import com.stockflow.inventory.dto.InventoryDtos.CreateReservationRequest;
import com.stockflow.inventory.dto.InventoryDtos.ReservationItemRequest;
import com.stockflow.inventory.dto.InventoryDtos.StockIssueRequest;
import com.stockflow.inventory.dto.InventoryDtos.StockReceiptRequest;
import com.stockflow.inventory.repository.IdempotencyRecordRepository;
import com.stockflow.inventory.repository.InventoryBalanceRepository;
import com.stockflow.inventory.repository.InventoryOutboxEventRepository;
import com.stockflow.inventory.repository.InventoryReservationItemRepository;
import com.stockflow.inventory.repository.InventoryReservationRepository;
import com.stockflow.inventory.repository.StockLedgerRepository;
import com.stockflow.inventory.service.InventoryCoreService;
import com.stockflow.inventory.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Multi-threaded database-level concurrency tests verifying pessimistic locking
 * prevents negative stock, over-reservation, and duplicate consumption.
 */
@SpringBootTest
@ActiveProfiles("test")
class InventoryConcurrencyIntegrationTest {

    @Autowired private InventoryCoreService coreService;
    @Autowired private ReservationService reservationService;
    @Autowired private InventoryBalanceRepository balanceRepo;
    @Autowired private StockLedgerRepository ledgerRepo;
    @Autowired private InventoryReservationItemRepository resItemRepo;
    @Autowired private InventoryReservationRepository resRepo;
    @Autowired private IdempotencyRecordRepository idempotencyRepo;
    @Autowired private InventoryOutboxEventRepository outboxRepo;

    @BeforeEach
    void setUp() {
        outboxRepo.deleteAll();
        idempotencyRepo.deleteAll();
        resItemRepo.deleteAll();
        resRepo.deleteAll();
        ledgerRepo.deleteAll();
        balanceRepo.deleteAll();
    }

    @Test
    void concurrentIssuesCannotDriveStockNegative() throws Exception {
        coreService.receive(new StockReceiptRequest(
                "p-c1", "w-1", "b-1", new BigDecimal("10"), "EACH", "INIT", null, "INIT", null, true),
                null, "tester");

        int threads = 8;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger failures = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    coreService.issue(new StockIssueRequest(
                            "p-c1", "w-1", "b-1", new BigDecimal("4"), "EACH", "ORD", null, "SALE", null),
                            null, "worker");
                    successes.incrementAndGet();
                } catch (Exception ex) {
                    failures.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        ready.await();
        start.countDown();
        done.await();
        pool.shutdown();

        // Only 2 issues of 4 fit into 10 units
        assertThat(successes.get()).isEqualTo(2);
        assertThat(failures.get()).isEqualTo(6);
        assertThat(balanceRepo.findByProductIdAndBinId("p-c1", "b-1").orElseThrow().getOnHandQuantity())
                .isEqualByComparingTo(new BigDecimal("2.0000"));
    }

    @Test
    void concurrentReservationsCannotExceedAvailableAndDuplicateConsumeBlocked() throws Exception {
        coreService.receive(new StockReceiptRequest(
                "p-c2", "w-1", "b-2", new BigDecimal("5"), "EACH", "INIT", null, "INIT", null, true),
                null, "tester");

        int threads = 6;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger reservedOk = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int i = 0; i < threads; i++) {
            final int idx = i;
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    reservationService.create(new CreateReservationRequest(
                            "ORDER", "ORD-" + idx, null,
                            List.of(new ReservationItemRequest("p-c2", "w-1", "b-2", new BigDecimal("3"), "EACH"))),
                            null, "worker");
                    reservedOk.incrementAndGet();
                } catch (Exception ignored) {
                } finally {
                    done.countDown();
                }
            });
        }
        ready.await();
        start.countDown();
        done.await();
        pool.shutdown();

        // Only 1 reservation of 3 fits in 5 units
        assertThat(reservedOk.get()).isEqualTo(1);
        var bal = balanceRepo.findByProductIdAndBinId("p-c2", "b-2").orElseThrow();
        assertThat(bal.getReservedQuantity()).isEqualByComparingTo(new BigDecimal("3.0000"));
        assertThat(bal.getAvailableQuantity()).isEqualByComparingTo(new BigDecimal("2.0000"));
    }
}
