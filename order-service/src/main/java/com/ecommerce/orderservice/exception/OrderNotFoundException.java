package com.ecommerce.orderservice.exception;

import org.springframework.http.HttpStatus;

public class OrderNotFoundException extends OrderBusinessException {
    public OrderNotFoundException(String orderId) {
        super(HttpStatus.NOT_FOUND, "Order not found. orderId=" + orderId);
    }
}
