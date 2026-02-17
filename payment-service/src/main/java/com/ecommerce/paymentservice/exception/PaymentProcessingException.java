package com.ecommerce.paymentservice.exception;

import org.springframework.http.HttpStatus;

public class PaymentProcessingException extends PaymentBusinessException {
    public PaymentProcessingException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
