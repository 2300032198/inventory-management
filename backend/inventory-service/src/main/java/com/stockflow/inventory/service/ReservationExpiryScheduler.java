package com.stockflow.inventory.service;

import com.stockflow.inventory.config.InventoryProperties;
import com.stockflow.inventory.entity.InventoryReservation;
import com.stockflow.inventory.repository.InventoryReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "stockflow.inventory.expiry", name = "enabled", havingValue = "true")
public class ReservationExpiryScheduler {
    private static final Logger log = LoggerFactory.getLogger(ReservationExpiryScheduler.class);

    private final InventoryReservationRepository reservationRepo;
    private final ReservationService reservationService;
    private final int batchSize;

    public ReservationExpiryScheduler(
            InventoryReservationRepository reservationRepo,
            ReservationService reservationService,
            InventoryProperties properties
    ) {
        this.reservationRepo = reservationRepo;
        this.reservationService = reservationService;
        this.batchSize = Math.max(1, properties.expiry().batchSize());
    }

    @Scheduled(fixedDelayString = "${stockflow.inventory.expiry.poll-interval-ms:30000}")
    public void expireOverdueReservations() {
        List<InventoryReservation> expired = reservationRepo.findExpired(Instant.now(), PageRequest.of(0, batchSize));
        for (InventoryReservation res : expired) {
            try {
                reservationService.expireReservation(res.getId(), "system-expiry");
                log.info("Expired reservation id={} number={}", res.getId(), res.getReservationNumber());
            } catch (Exception ex) {
                log.warn("Could not expire reservation id={}: {}", res.getId(), ex.getMessage());
            }
        }
    }
}
