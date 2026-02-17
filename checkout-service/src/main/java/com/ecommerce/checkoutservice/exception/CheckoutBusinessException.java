package com.ecommerce.checkoutservice.exception;

import org.springframework.http.HttpStatus;

public abstract class CheckoutBusinessException extends RuntimeException {

    private final HttpStatus status;

    protected CheckoutBusinessException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
