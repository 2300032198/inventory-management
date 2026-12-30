package com.stockflow.notification.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.notification.service.DlqService;
import com.stockflow.notification.service.NotificationService;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationKafkaConsumerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void processesValidMessageWithoutRetryOrDlq() {
        NotificationService notificationService = mock(NotificationService.class);
        DlqService dlqService = mock(DlqService.class);
        NotificationKafkaConsumer consumer = new NotificationKafkaConsumer(notificationService, dlqService, objectMapper, 3, 0);
        String payload = "{\"eventId\":\"evt-1\",\"eventType\":\"PurchaseOrderApproved\"}";
        when(notificationService.processEvent("stockflow.procurement.events.v1", payload)).thenReturn(true);

        consumer.handleMessage("stockflow.procurement.events.v1", 2, 10L, payload);

        verify(notificationService, times(1)).processEvent("stockflow.procurement.events.v1", payload);
        verify(dlqService, never()).recordFailure(any(), any(), any(), any(), any());
    }

    @Test
    void routesMalformedJsonImmediatelyToDlqWithoutRetry() {
        NotificationService notificationService = mock(NotificationService.class);
        DlqService dlqService = mock(DlqService.class);
        NotificationKafkaConsumer consumer = new NotificationKafkaConsumer(notificationService, dlqService, objectMapper, 3, 0);

        consumer.handleMessage("stockflow.inventory.events.v1", 1, 5L, "{not-valid-json");

        verify(notificationService, never()).processEvent(anyString(), anyString());
        verify(dlqService, times(1)).recordFailure(isNull(), eq("stockflow.inventory.events.v1"),
                eq("MalformedJsonEvent"), eq("{not-valid-json"), anyString());
    }

    @Test
    void retriesTransientFailureAndSucceedsOnSecondAttempt() {
        NotificationService notificationService = mock(NotificationService.class);
        DlqService dlqService = mock(DlqService.class);
        NotificationKafkaConsumer consumer = new NotificationKafkaConsumer(notificationService, dlqService, objectMapper, 3, 0);
        String payload = "{\"eventId\":\"evt-2\",\"eventType\":\"LowStockAlert\"}";
        when(notificationService.processEvent("stockflow.inventory.events.v1", payload))
                .thenThrow(new RuntimeException("temporary DB timeout"))
                .thenReturn(true);

        consumer.handleMessage("stockflow.inventory.events.v1", 4, 42L, payload);

        verify(notificationService, times(2)).processEvent("stockflow.inventory.events.v1", payload);
        verify(dlqService, never()).recordFailure(any(), any(), any(), any(), any());
    }

    @Test
    void routesToDlqAfterExhaustingRetryBudget() {
        NotificationService notificationService = mock(NotificationService.class);
        DlqService dlqService = mock(DlqService.class);
        NotificationKafkaConsumer consumer = new NotificationKafkaConsumer(notificationService, dlqService, objectMapper, 3, 0);
        String payload = "{\"eventId\":\"evt-3\",\"eventType\":\"PurchaseOrderRejected\"}";
        when(notificationService.processEvent("stockflow.procurement.events.v1", payload))
                .thenThrow(new IllegalStateException("persistent constraint failure"));

        consumer.handleMessage("stockflow.procurement.events.v1", 0, 99L, payload);

        verify(notificationService, times(3)).processEvent("stockflow.procurement.events.v1", payload);
        verify(dlqService, times(1)).recordFailure(eq("evt-3"), eq("stockflow.procurement.events.v1"),
                eq("PurchaseOrderRejected"), eq(payload), eq("persistent constraint failure"));
    }
}
