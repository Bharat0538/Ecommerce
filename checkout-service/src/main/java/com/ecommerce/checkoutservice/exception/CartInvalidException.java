package com.ecommerce.checkoutservice.exception;

import org.springframework.http.HttpStatus;

public class CartInvalidException extends CheckoutBusinessException {
    public CartInvalidException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
