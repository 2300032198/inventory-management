package com.stockflow.notification.exception;

import org.springframework.http.HttpStatus;

public class NotificationException extends RuntimeException {
    private final String code;
    private final HttpStatus status;

    public NotificationException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public String getCode() { return code; }
    public HttpStatus getStatus() { return status; }
}
