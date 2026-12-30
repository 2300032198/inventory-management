package com.stockflow.notification.controller;

import com.stockflow.notification.dto.PagedResponse;
import com.stockflow.notification.entity.NotificationDlqReplayHistory;
import com.stockflow.notification.security.StockFlowPrincipal;
import com.stockflow.notification.service.DlqService;
import com.stockflow.notification.service.DlqService.DlqEventResponse;
import com.stockflow.notification.service.DlqService.ReplayResult;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications/dlq")
@PreAuthorize("hasRole('ADMIN')")
public class DlqController {

    public record BatchReplayRequest(@NotEmpty List<String> ids) {}

    private final DlqService dlqService;

    public DlqController(DlqService dlqService) {
        this.dlqService = dlqService;
    }

    @GetMapping
    public PagedResponse<DlqEventResponse> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return dlqService.list(status, PageRequest.of(page, Math.min(size, 100)));
    }

    @GetMapping("/{id}/history")
    public List<NotificationDlqReplayHistory> history(@PathVariable String id) {
        return dlqService.history(id);
    }

    @PostMapping("/{id}/replay")
    public ReplayResult replayOne(@PathVariable String id,
                                  @AuthenticationPrincipal StockFlowPrincipal principal) {
        return dlqService.replayOne(id, principal.userId());
    }

    @PostMapping("/replay-batch")
    public List<ReplayResult> replayBatch(@RequestBody BatchReplayRequest req,
                                          @AuthenticationPrincipal StockFlowPrincipal principal) {
        return dlqService.replayBatch(req.ids(), principal.userId());
    }
}
