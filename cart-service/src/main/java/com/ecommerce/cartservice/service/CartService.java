package com.ecommerce.cartservice.service;

import com.ecommerce.cartservice.dto.request.AddCartItemRequest;
import com.ecommerce.cartservice.dto.request.UpdateCartItemRequest;
import com.ecommerce.cartservice.dto.response.CartValidationResponse;
import com.ecommerce.cartservice.model.Cart;

public interface CartService {
    Cart getCart(String userId);
    void clearCart(String userId);
    Cart addItem(String userId, AddCartItemRequest request);
    Cart updateItem(String userId, String itemId, UpdateCartItemRequest request);
    Cart removeItem(String userId, String itemId);
    CartValidationResponse validateCart(String userId);
}
