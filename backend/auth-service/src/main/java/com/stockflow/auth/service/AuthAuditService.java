package com.stockflow.auth.service;

import com.stockflow.auth.domain.AuthAuditLog;
import com.stockflow.auth.domain.AuthEventType;
import com.stockflow.auth.repository.AuthAuditLogRepository;
import com.stockflow.auth.security.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthAuditService {

    private final AuthAuditLogRepository auditLogRepository;

    public AuthAuditService(AuthAuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(
            String userId,
            String email,
            AuthEventType eventType,
            boolean success,
            String clientIp,
            String userAgent,
            String failureReason
    ) {
        saveEntry(userId, email, eventType, success, clientIp, userAgent, failureReason);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void recordInCurrentTx(
            String userId,
            String email,
            AuthEventType eventType,
            boolean success,
            String clientIp,
            String userAgent,
            String failureReason
    ) {
        saveEntry(userId, email, eventType, success, clientIp, userAgent, failureReason);
    }

    private void saveEntry(
            String userId,
            String email,
            AuthEventType eventType,
            boolean success,
            String clientIp,
            String userAgent,
            String failureReason
    ) {
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        AuthAuditLog entry = new AuthAuditLog(
                userId,
                email,
                eventType,
                success,
                clientIp,
                userAgent,
                failureReason,
                correlationId
        );
        auditLogRepository.save(entry);
    }
}
