package com.ecommerce.checkoutservice.event;

import java.util.Map;

public interface CheckoutEventPublisher {
    void publishOrderPlaced(Map<String, Object> payload);
}
