package com.stockflow.procurement.exception;

import org.springframework.http.HttpStatus;

public class ProcurementException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public ProcurementException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public ProcurementException(String code, String message, HttpStatus status) {
        this(status, code, message);
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
}
