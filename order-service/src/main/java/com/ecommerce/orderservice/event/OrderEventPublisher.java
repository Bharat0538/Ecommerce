package com.ecommerce.orderservice.event;

import com.ecommerce.orderservice.model.OrderDetail;

public interface OrderEventPublisher {
    void publishOrderCancelled(OrderDetail order, String reason);
}
