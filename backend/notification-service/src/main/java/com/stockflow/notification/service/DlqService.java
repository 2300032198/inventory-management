package com.stockflow.notification.service;

import com.stockflow.notification.dto.PagedResponse;
import com.stockflow.notification.entity.NotificationDlqEvent;
import com.stockflow.notification.entity.NotificationDlqReplayHistory;
import com.stockflow.notification.exception.NotificationException;
import com.stockflow.notification.repository.NotificationDlqEventRepository;
import com.stockflow.notification.repository.NotificationDlqReplayHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class DlqService {

    public static final int MAX_BATCH_SIZE = 25;

    public record DlqEventResponse(
            String id,
            String eventId,
            String topic,
            String eventType,
            String failureReason,
            String status,
            int replayCount,
            Instant failedAt,
            Instant lastReplayedAt
    ) {}

    public record ReplayResult(String dlqRecordId, String eventId, String outcome, String errorMessage) {}

    private final NotificationDlqEventRepository dlqRepo;
    private final NotificationDlqReplayHistoryRepository historyRepo;
    private final NotificationService notificationService;

    public DlqService(NotificationDlqEventRepository dlqRepo,
                      NotificationDlqReplayHistoryRepository historyRepo,
                      NotificationService notificationService) {
        this.dlqRepo = dlqRepo;
        this.historyRepo = historyRepo;
        this.notificationService = notificationService;
    }

    @Transactional
    public NotificationDlqEvent recordFailure(String eventId, String topic, String eventType, String payload, String reason) {
        String safeEventId = (eventId == null || eventId.isBlank()) ? "dlq-" + UUID.randomUUID() : eventId;
        return dlqRepo.findByEventId(safeEventId).map(existing -> {
            existing.recordReplayFailed(reason);
            return dlqRepo.save(existing);
        }).orElseGet(() -> dlqRepo.save(new NotificationDlqEvent(
                safeEventId, topic, eventType == null ? "UnknownEvent" : eventType,
                payload == null ? "{}" : payload, reason
        )));
    }

    @Transactional(readOnly = true)
    public PagedResponse<DlqEventResponse> list(String status, Pageable pageable) {
        Page<NotificationDlqEvent> page = (status == null || status.isBlank())
                ? dlqRepo.findAllByOrderByFailedAtDesc(pageable)
                : dlqRepo.findByStatusOrderByFailedAtDesc(status.trim().toUpperCase(), pageable);
        List<DlqEventResponse> content = page.getContent().stream().map(this::toResponse).toList();
        return new PagedResponse<>(content, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<NotificationDlqReplayHistory> history(String dlqRecordId) {
        return historyRepo.findByDlqRecordIdOrderByReplayedAtDesc(dlqRecordId);
    }

    @Transactional
    public ReplayResult replayOne(String dlqRecordId, String actorId) {
        NotificationDlqEvent rec = dlqRepo.findById(dlqRecordId)
                .orElseThrow(() -> new NotificationException("DLQ_NOT_FOUND", "DLQ record not found: " + dlqRecordId, HttpStatus.NOT_FOUND));
        if ("REPLAYED".equals(rec.getStatus())) {
            historyRepo.save(new NotificationDlqReplayHistory(rec.getId(), rec.getEventId(), actorId, "SKIPPED_DUPLICATE", "Already replayed"));
            return new ReplayResult(rec.getId(), rec.getEventId(), "SKIPPED_DUPLICATE", "Already replayed");
        }
        try {
            boolean processed = notificationService.processEvent(rec.getTopic(), rec.getPayload());
            if (processed) {
                rec.recordReplaySucceeded();
                dlqRepo.save(rec);
                historyRepo.save(new NotificationDlqReplayHistory(rec.getId(), rec.getEventId(), actorId, "SUCCEEDED", null));
                return new ReplayResult(rec.getId(), rec.getEventId(), "SUCCEEDED", null);
            } else {
                rec.recordReplayDuplicate();
                dlqRepo.save(rec);
                historyRepo.save(new NotificationDlqReplayHistory(rec.getId(), rec.getEventId(), actorId, "SKIPPED_DUPLICATE", "Event already present in consumer inbox"));
                return new ReplayResult(rec.getId(), rec.getEventId(), "SKIPPED_DUPLICATE", "Event already present in consumer inbox");
            }
        } catch (Exception ex) {
            rec.recordReplayFailed(ex.getMessage());
            dlqRepo.save(rec);
            historyRepo.save(new NotificationDlqReplayHistory(rec.getId(), rec.getEventId(), actorId, "FAILED", ex.getMessage()));
            return new ReplayResult(rec.getId(), rec.getEventId(), "FAILED", ex.getMessage());
        }
    }

    @Transactional
    public List<ReplayResult> replayBatch(List<String> dlqRecordIds, String actorId) {
        if (dlqRecordIds == null || dlqRecordIds.isEmpty()) {
            throw new NotificationException("EMPTY_BATCH", "At least one DLQ record ID is required", HttpStatus.BAD_REQUEST);
        }
        if (dlqRecordIds.size() > MAX_BATCH_SIZE) {
            throw new NotificationException("BATCH_TOO_LARGE", "Batch replay is capped at " + MAX_BATCH_SIZE + " events", HttpStatus.BAD_REQUEST);
        }
        List<ReplayResult> results = new ArrayList<>();
        for (String id : dlqRecordIds) {
            results.add(replayOne(id, actorId));
        }
        return results;
    }

    private DlqEventResponse toResponse(NotificationDlqEvent e) {
        return new DlqEventResponse(
                e.getId(), e.getEventId(), e.getTopic(), e.getEventType(),
                e.getFailureReason(), e.getStatus(), e.getReplayCount(),
                e.getFailedAt(), e.getLastReplayedAt()
        );
    }
}
