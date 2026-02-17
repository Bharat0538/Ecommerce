package com.ecommerce.cartservice.event;

import com.ecommerce.cartservice.model.Cart;
import com.ecommerce.cartservice.model.CartItem;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(CartEventPublisher.class)
public class NoOpCartEventPublisher implements CartEventPublisher {
    @Override
    public void publishCartUpdated(Cart cart, String action, CartItem item) {
        // no-op for local/dev when Kafka is disabled
    }
}
