package com.example.inventoryservice.exception;

import org.springframework.http.HttpStatus;

public class InsufficientStockException extends InventoryBusinessException {
    public InsufficientStockException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
