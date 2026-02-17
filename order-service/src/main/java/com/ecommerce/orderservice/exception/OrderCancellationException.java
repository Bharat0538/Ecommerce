package com.ecommerce.orderservice.exception;

import org.springframework.http.HttpStatus;

public class OrderCancellationException extends OrderBusinessException {
    public OrderCancellationException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
