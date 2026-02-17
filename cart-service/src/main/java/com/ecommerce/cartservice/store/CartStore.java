package com.ecommerce.cartservice.store;

import com.ecommerce.cartservice.model.Cart;

import java.util.Optional;

public interface CartStore {
    Optional<Cart> findByUserId(String userId);
    Cart save(String userId, Cart cart);
    void deleteByUserId(String userId);
}
