package com.stockflow.warehouse.exception;

import org.springframework.http.HttpStatus;

public class WarehouseException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public WarehouseException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
}
