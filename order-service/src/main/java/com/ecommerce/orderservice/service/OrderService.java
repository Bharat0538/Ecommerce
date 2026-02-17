package com.ecommerce.orderservice.service;

import com.ecommerce.orderservice.dto.request.CancelOrderRequest;
import com.ecommerce.orderservice.dto.response.OrderPageResponse;
import com.ecommerce.orderservice.dto.response.OrderResponse;
import com.ecommerce.orderservice.model.OrderDetail;
import com.ecommerce.orderservice.model.OrderStatus;
import com.ecommerce.orderservice.model.OrderTracking;

import java.time.LocalDate;

public interface OrderService {
    OrderPageResponse getOrders(String userId, int page, int size, OrderStatus status, LocalDate startDate, LocalDate endDate);

    OrderDetail getOrderById(String userId, String orderId);

    OrderResponse cancelOrder(String userId, String orderId, CancelOrderRequest request);

    OrderTracking getOrderTracking(String userId, String orderId);
}
