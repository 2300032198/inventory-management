package com.stockflow.procurement.service;

import com.stockflow.procurement.config.ProcurementProperties;
import com.stockflow.procurement.entity.PurchaseOrderReceipt;
import com.stockflow.procurement.repository.PurchaseOrderReceiptRepository;
import com.stockflow.procurement.security.ServiceTokenIssuer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
public class InventoryReceiptRetryScheduler {

    private static final Logger log = LoggerFactory.getLogger(InventoryReceiptRetryScheduler.class);
    private static final int BATCH_SIZE = 25;

    private final PurchaseOrderReceiptRepository receiptRepo;
    private final ExternalProcurementClient externalClient;
    private final ProcurementProperties properties;
    private final ServiceTokenIssuer serviceTokenIssuer;

    public InventoryReceiptRetryScheduler(PurchaseOrderReceiptRepository receiptRepo,
                                          ExternalProcurementClient externalClient,
                                          ProcurementProperties properties,
                                          ServiceTokenIssuer serviceTokenIssuer) {
        this.receiptRepo = receiptRepo;
        this.externalClient = externalClient;
        this.properties = properties;
        this.serviceTokenIssuer = serviceTokenIssuer;
    }

    @Scheduled(fixedDelayString = "${stockflow.procurement.receipt-retry.poll-interval-ms:15000}")
    @Transactional
    public void dispatchPendingReceipts() {
        if (properties.receiptRetry() == null || !properties.receiptRetry().enabled()) {
            return;
        }
        if (!externalClient.isInventoryDispatchEnabled()) {
            return;
        }
        int maxRetries = Math.max(1, properties.receiptRetry().maxRetries());
        List<PurchaseOrderReceipt> ready = receiptRepo.findReadyToDispatch(Instant.now(), PageRequest.of(0, BATCH_SIZE));
        for (PurchaseOrderReceipt receipt : ready) {
            receipt.markProcessing();
            receiptRepo.saveAndFlush(receipt);
            try {
                ExternalProcurementClient.InventoryReceiptResult res = externalClient.postInventoryReceipt(
                        receipt.getProductId(),
                        receipt.getWarehouseId(),
                        receipt.getBinId(),
                        receipt.getAcceptedQuantity(),
                        receipt.getUnitOfMeasure(),
                        receipt.getGrnId(),
                        "Automated GRN receipt dispatch for PO " + receipt.getPurchaseOrderId(),
                        receipt.getIdempotencyKey(),
                        serviceTokenIssuer.issueInventoryReceiptToken()
                );
                receipt.markSucceeded(res.balanceId());
            } catch (Exception ex) {
                log.warn("Inventory receipt dispatch failed id={} attempt={}: {}",
                        receipt.getId(), receipt.getAttemptCount(), ex.getMessage());
                receipt.markFailed(ex.getMessage(), maxRetries);
            }
            receiptRepo.save(receipt);
        }
    }
}
