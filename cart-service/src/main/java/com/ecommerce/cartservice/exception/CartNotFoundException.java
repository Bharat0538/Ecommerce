package com.ecommerce.cartservice.exception;

import org.springframework.http.HttpStatus;

public class CartNotFoundException extends CartBusinessException {
    public CartNotFoundException(String userId) {
        super("Cart not found for userId=" + userId, HttpStatus.NOT_FOUND);
    }
}
