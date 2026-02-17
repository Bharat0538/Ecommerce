package com.ecommerce.orderservice.store;

import com.ecommerce.orderservice.model.OrderDetail;

import java.util.List;
import java.util.Optional;

public interface OrderStore {
    List<OrderDetail> findByUserId(String userId);

    Optional<OrderDetail> findByUserIdAndOrderId(String userId, String orderId);

    OrderDetail save(OrderDetail order);

    void saveAll(String userId, List<OrderDetail> orders);
}
