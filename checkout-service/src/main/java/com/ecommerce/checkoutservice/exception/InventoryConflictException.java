package com.ecommerce.checkoutservice.exception;

import org.springframework.http.HttpStatus;

public class InventoryConflictException extends CheckoutBusinessException {
    public InventoryConflictException(String message) {
        super(message, HttpStatus.CONFLICT);
    }
}
