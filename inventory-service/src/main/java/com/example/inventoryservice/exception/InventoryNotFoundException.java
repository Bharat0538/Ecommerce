package com.example.inventoryservice.exception;

import org.springframework.http.HttpStatus;

public class InventoryNotFoundException extends InventoryBusinessException {
    public InventoryNotFoundException(String productId) {
        super(HttpStatus.NOT_FOUND, "Product not found. productId=" + productId);
    }
}
