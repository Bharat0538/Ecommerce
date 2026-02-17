package com.ecommerce.cartservice.event;

import com.ecommerce.cartservice.model.Cart;
import com.ecommerce.cartservice.model.CartItem;

public interface CartEventPublisher {
    void publishCartUpdated(Cart cart, String action, CartItem item);
}
