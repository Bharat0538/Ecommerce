package com.ecommerce.checkoutservice.event;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@ConditionalOnMissingBean(CheckoutEventPublisher.class)
public class NoOpCheckoutEventPublisher implements CheckoutEventPublisher {
    @Override
    public void publishOrderPlaced(Map<String, Object> payload) {
    }
}
