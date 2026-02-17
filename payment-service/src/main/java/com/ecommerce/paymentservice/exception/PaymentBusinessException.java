package com.ecommerce.paymentservice.exception;

import org.springframework.http.HttpStatus;

public class PaymentBusinessException extends RuntimeException {

    private final HttpStatus status;

    public PaymentBusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
