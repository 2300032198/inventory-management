package com.stockflow.notification.controller;

import com.stockflow.notification.dto.NotificationDtos.NotificationResponse;
import com.stockflow.notification.dto.NotificationDtos.PreferenceResponse;
import com.stockflow.notification.dto.NotificationDtos.UnreadCountResponse;
import com.stockflow.notification.dto.NotificationDtos.UpdatePreferenceRequest;
import com.stockflow.notification.dto.PagedResponse;
import com.stockflow.notification.security.StockFlowPrincipal;
import com.stockflow.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('NOTIFICATION_VIEW')")
    public PagedResponse<NotificationResponse> listMyNotifications(
            @AuthenticationPrincipal StockFlowPrincipal principal,
            @RequestParam(required = false) Boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return notificationService.listForUser(principal.userId(), unreadOnly, PageRequest.of(page, size));
    }

    @GetMapping("/unread-count")
    @PreAuthorize("hasAuthority('NOTIFICATION_VIEW')")
    public UnreadCountResponse unreadCount(@AuthenticationPrincipal StockFlowPrincipal principal) {
        return new UnreadCountResponse(notificationService.unreadCount(principal.userId()));
    }

    @PostMapping("/{id}/read")
    @PreAuthorize("hasAuthority('NOTIFICATION_MARK_READ')")
    public NotificationResponse markRead(@PathVariable String id,
                                         @AuthenticationPrincipal StockFlowPrincipal principal) {
        return notificationService.markRead(id, principal.userId());
    }

    @PostMapping("/read-all")
    @PreAuthorize("hasAuthority('NOTIFICATION_MARK_READ')")
    public Map<String, Integer> markAllRead(@AuthenticationPrincipal StockFlowPrincipal principal) {
        return Map.of("updated", notificationService.markAllRead(principal.userId()));
    }

    @GetMapping("/preferences")
    @PreAuthorize("hasAuthority('NOTIFICATION_MANAGE_PREFERENCES') or hasAuthority('NOTIFICATION_VIEW')")
    public List<PreferenceResponse> getPreferences(@AuthenticationPrincipal StockFlowPrincipal principal) {
        return notificationService.getPreferences(principal.userId());
    }

    @PutMapping("/preferences")
    @PreAuthorize("hasAuthority('NOTIFICATION_MANAGE_PREFERENCES')")
    public PreferenceResponse updatePreference(@AuthenticationPrincipal StockFlowPrincipal principal,
                                               @Valid @RequestBody UpdatePreferenceRequest req) {
        return notificationService.updatePreference(principal.userId(), req);
    }
}
