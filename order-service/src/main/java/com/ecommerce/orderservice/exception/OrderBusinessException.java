package com.ecommerce.orderservice.exception;

import org.springframework.http.HttpStatus;

public class OrderBusinessException extends RuntimeException {

    private final HttpStatus status;

    public OrderBusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
