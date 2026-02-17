package com.ecommerce.orderservice.store;

import com.ecommerce.orderservice.model.OrderDetail;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
@Primary
public class InMemoryOrderStore implements OrderStore {

    private final ConcurrentMap<String, ConcurrentMap<String, OrderDetail>> byUser = new ConcurrentHashMap<>();

    @Override
    public List<OrderDetail> findByUserId(String userId) {
        ConcurrentMap<String, OrderDetail> orders = byUser.get(userId);
        if (orders == null) {
            return new ArrayList<>();
        }
        List<OrderDetail> data = new ArrayList<>(orders.values());
        data.sort(Comparator.comparing(OrderDetail::getCreatedAt).reversed());
        return data;
    }

    @Override
    public Optional<OrderDetail> findByUserIdAndOrderId(String userId, String orderId) {
        ConcurrentMap<String, OrderDetail> orders = byUser.get(userId);
        if (orders == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(orders.get(orderId));
    }

    @Override
    public OrderDetail save(OrderDetail order) {
        byUser.computeIfAbsent(order.getUserId(), key -> new ConcurrentHashMap<>())
                .put(order.getOrderId(), order);
        return order;
    }

    @Override
    public void saveAll(String userId, List<OrderDetail> orders) {
        ConcurrentMap<String, OrderDetail> map = byUser.computeIfAbsent(userId, key -> new ConcurrentHashMap<>());
        for (OrderDetail order : orders) {
            map.put(order.getOrderId(), order);
        }
    }
}
