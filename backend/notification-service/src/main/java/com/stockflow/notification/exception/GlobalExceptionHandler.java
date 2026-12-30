package com.stockflow.notification.exception;

import com.stockflow.notification.dto.ApiErrorResponse;
import com.stockflow.notification.security.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotificationException.class)
    ResponseEntity<ApiErrorResponse> handleDomain(NotificationException ex, HttpServletRequest req) {
        return ResponseEntity.status(ex.getStatus()).body(new ApiErrorResponse(
                Instant.now(), ex.getStatus().value(), ex.getCode(), ex.getMessage(),
                req.getRequestURI(), MDC.get(CorrelationIdFilter.MDC_KEY), List.of()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage()).toList();
        return ResponseEntity.badRequest().body(new ApiErrorResponse(
                Instant.now(), HttpStatus.BAD_REQUEST.value(), "VALIDATION_ERROR",
                "Request validation failed", req.getRequestURI(),
                MDC.get(CorrelationIdFilter.MDC_KEY), details
        ));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiErrorResponse> handleDenied(AccessDeniedException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiErrorResponse(
                Instant.now(), HttpStatus.FORBIDDEN.value(), "FORBIDDEN",
                "Access denied", req.getRequestURI(), MDC.get(CorrelationIdFilter.MDC_KEY), List.of()
        ));
    }
}
