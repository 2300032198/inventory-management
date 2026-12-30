package com.stockflow.supplier.exception;

import org.springframework.http.HttpStatus;

public class SupplierException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public SupplierException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
}
