package com.ecommerce.checkoutservice.exception;

import org.springframework.http.HttpStatus;

public class PaymentFailedException extends CheckoutBusinessException {
    public PaymentFailedException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
