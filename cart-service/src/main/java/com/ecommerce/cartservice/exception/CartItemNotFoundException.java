package com.ecommerce.cartservice.exception;

import org.springframework.http.HttpStatus;

public class CartItemNotFoundException extends CartBusinessException {
    public CartItemNotFoundException(String itemId) {
        super("Item not found in cart. itemId=" + itemId, HttpStatus.NOT_FOUND);
    }
}
