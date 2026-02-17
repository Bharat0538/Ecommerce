package com.ecommerce.orderservice.event;

import com.ecommerce.orderservice.model.OrderDetail;
import org.springframework.stereotype.Component;

@Component
public class NoOpOrderEventPublisher implements OrderEventPublisher {
    @Override
    public void publishOrderCancelled(OrderDetail order, String reason) {
        // Intentionally no-op for local/dev when Kafka is disabled.
    }
}
