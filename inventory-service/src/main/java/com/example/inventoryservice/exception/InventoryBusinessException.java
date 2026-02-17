package com.example.inventoryservice.exception;

import org.springframework.http.HttpStatus;

public class InventoryBusinessException extends RuntimeException {

    private final HttpStatus status;

    public InventoryBusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
