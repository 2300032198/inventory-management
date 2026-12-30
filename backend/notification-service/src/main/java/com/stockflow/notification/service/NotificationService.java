package com.stockflow.notification.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.notification.dto.NotificationDtos.NotificationResponse;
import com.stockflow.notification.dto.NotificationDtos.PreferenceResponse;
import com.stockflow.notification.dto.NotificationDtos.UpdatePreferenceRequest;
import com.stockflow.notification.dto.PagedResponse;
import com.stockflow.notification.entity.DeliveryStatus;
import com.stockflow.notification.entity.Notification;
import com.stockflow.notification.entity.NotificationChannel;
import com.stockflow.notification.entity.NotificationConsumerInbox;
import com.stockflow.notification.entity.NotificationDeliveryAttempt;
import com.stockflow.notification.entity.NotificationPreference;
import com.stockflow.notification.entity.NotificationSeverity;
import com.stockflow.notification.entity.NotificationTemplate;
import com.stockflow.notification.exception.NotificationException;
import com.stockflow.notification.repository.NotificationConsumerInboxRepository;
import com.stockflow.notification.repository.NotificationDeliveryAttemptRepository;
import com.stockflow.notification.repository.NotificationPreferenceRepository;
import com.stockflow.notification.repository.NotificationRepository;
import com.stockflow.notification.repository.NotificationTemplateRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notifRepo;
    private final NotificationPreferenceRepository prefRepo;
    private final NotificationDeliveryAttemptRepository attemptRepo;
    private final NotificationTemplateRepository templateRepo;
    private final NotificationConsumerInboxRepository inboxRepo;
    private final ObjectMapper objectMapper;

    public NotificationService(NotificationRepository notifRepo,
                               NotificationPreferenceRepository prefRepo,
                               NotificationDeliveryAttemptRepository attemptRepo,
                               NotificationTemplateRepository templateRepo,
                               NotificationConsumerInboxRepository inboxRepo,
                               ObjectMapper objectMapper) {
        this.notifRepo = notifRepo;
        this.prefRepo = prefRepo;
        this.attemptRepo = attemptRepo;
        this.templateRepo = templateRepo;
        this.inboxRepo = inboxRepo;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public boolean processEvent(String topic, String rawJson) {
        try {
            JsonNode root = objectMapper.readTree(rawJson);
            String eventId = root.path("eventId").asText(null);
            String eventType = root.path("eventType").asText("UnknownEvent");
            if (eventId == null || eventId.isBlank()) {
                log.warn("Ignoring event without eventId on topic={}", topic);
                return false;
            }
            if (inboxRepo.existsById(eventId)) {
                log.debug("Skipping duplicate eventId={} on topic={}", eventId, topic);
                return false;
            }

            NotificationConsumerInbox inbox = inboxRepo.save(
                    new NotificationConsumerInbox(eventId, topic, eventType, "RECEIVED")
            );

            JsonNode payload = root.path("payload");
            String recipientId = resolveRecipient(eventType, root, payload);
            if (recipientId != null && !recipientId.isBlank()) {
                boolean inAppEnabled = prefRepo.findByUserIdAndEventType(recipientId, eventType)
                        .map(NotificationPreference::isInAppEnabled)
                        .orElse(true);

                Optional<NotificationTemplate> tplOpt = templateRepo.findByEventTypeAndChannelAndActiveTrue(eventType, NotificationChannel.IN_APP);
                String title = tplOpt.map(t -> render(t.getTitleTemplate(), payload)).orElse(eventType);
                String body = tplOpt.map(t -> render(t.getBodyTemplate(), payload)).orElse("Event " + eventType + " occurred.");
                NotificationSeverity severity = tplOpt.map(NotificationTemplate::getDefaultSeverity).orElse(NotificationSeverity.INFO);

                String refType = eventType.startsWith("PurchaseOrder") ? "PURCHASE_ORDER"
                        : eventType.startsWith("GoodsReceivingNote") ? "GRN"
                        : "INVENTORY";
                String refId = root.path("aggregateId").asText(null);
                String correlationId = root.path("correlationId").asText(null);

                DeliveryStatus status = inAppEnabled ? DeliveryStatus.DELIVERED : DeliveryStatus.SKIPPED;
                Notification saved = notifRepo.save(new Notification(
                        recipientId, eventId, eventType, NotificationChannel.IN_APP,
                        severity, title, body, refType, refId, status, correlationId
                ));
                attemptRepo.save(new NotificationDeliveryAttempt(saved.getId(), NotificationChannel.IN_APP, status, null));
            }

            inbox.markProcessed();
            inboxRepo.save(inbox);
            return true;
        } catch (Exception ex) {
            log.warn("Failed processing notification event from topic={}: {}", topic, ex.getMessage());
            throw new IllegalStateException("Failed to process event from " + topic, ex);
        }
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationResponse> listForUser(String userId, Boolean unreadOnly, Pageable pageable) {
        Page<Notification> page = Boolean.TRUE.equals(unreadOnly)
                ? notifRepo.findByRecipientIdAndReadOrderByCreatedAtDesc(userId, false, pageable)
                : notifRepo.findByRecipientIdOrderByCreatedAtDesc(userId, pageable);
        List<NotificationResponse> content = page.getContent().stream().map(this::toResponse).toList();
        return new PagedResponse<>(content, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    @Transactional(readOnly = true)
    public long unreadCount(String userId) {
        return notifRepo.countByRecipientIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markRead(String id, String userId) {
        Notification n = notifRepo.findByIdAndRecipientId(id, userId)
                .orElseThrow(() -> new NotificationException("NOTIFICATION_NOT_FOUND", "Notification not found", HttpStatus.NOT_FOUND));
        n.markRead();
        return toResponse(notifRepo.save(n));
    }

    @Transactional
    public int markAllRead(String userId) {
        return notifRepo.markAllReadByRecipientId(userId, Instant.now());
    }

    @Transactional(readOnly = true)
    public List<PreferenceResponse> getPreferences(String userId) {
        return prefRepo.findByUserId(userId).stream()
                .map(p -> new PreferenceResponse(p.getId(), p.getEventType(), p.isInAppEnabled(), p.isEmailEnabled(), p.getUpdatedAt()))
                .toList();
    }

    @Transactional
    public PreferenceResponse updatePreference(String userId, UpdatePreferenceRequest req) {
        NotificationPreference pref = prefRepo.findByUserIdAndEventType(userId, req.eventType())
                .orElseGet(() -> new NotificationPreference(userId, req.eventType(), req.inAppEnabled(), req.emailEnabled()));
        pref.update(req.inAppEnabled(), req.emailEnabled());
        pref = prefRepo.save(pref);
        return new PreferenceResponse(pref.getId(), pref.getEventType(), pref.isInAppEnabled(), pref.isEmailEnabled(), pref.getUpdatedAt());
    }

    private String resolveRecipient(String eventType, JsonNode root, JsonNode payload) {
        // Prefer explicit createdBy / requesterId on procurement outcomes so the originator gets notified
        String createdBy = payload.path("createdBy").asText("");
        if (!createdBy.isBlank() && (
                eventType.equals("PurchaseOrderApproved")
                        || eventType.equals("PurchaseOrderRejected")
                        || eventType.equals("PurchaseOrderPartiallyReceived")
                        || eventType.equals("PurchaseOrderFullyReceived"))) {
            return createdBy;
        }
        String requester = payload.path("requesterId").asText("");
        if (!requester.isBlank()) {
            return requester;
        }
        String recipient = payload.path("recipientId").asText("");
        if (!recipient.isBlank()) {
            return recipient;
        }
        String actor = root.path("actorId").asText("");
        return actor.isBlank() ? null : actor;
    }

    private String render(String template, JsonNode payload) {
        String out = template;
        if (payload != null && payload.isObject()) {
            var fields = payload.fields();
            while (fields.hasNext()) {
                var entry = fields.next();
                out = out.replace("{{" + entry.getKey() + "}}", entry.getValue().asText(""));
            }
        }
        return out.length() > 1000 ? out.substring(0, 1000) : out;
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(), n.getEventId(), n.getEventType(), n.getChannel(), n.getSeverity(),
                n.getTitle(), n.getMessage(), n.getReferenceType(), n.getReferenceId(),
                n.isRead(), n.getReadAt(), n.getDeliveryStatus(), n.getCreatedAt()
        );
    }
}
