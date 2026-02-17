package com.ecommerce.orderservice.controller;

import com.ecommerce.orderservice.dto.request.CancelOrderRequest;
import com.ecommerce.orderservice.dto.response.OrderPageResponse;
import com.ecommerce.orderservice.dto.response.OrderResponse;
import com.ecommerce.orderservice.model.OrderDetail;
import com.ecommerce.orderservice.model.OrderStatus;
import com.ecommerce.orderservice.model.OrderTracking;
import com.ecommerce.orderservice.service.OrderService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public OrderPageResponse getOrders(Authentication authentication,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size,
                                       @RequestParam(required = false) OrderStatus status,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String userId = authentication.getName();
        log.info("OrderController::getOrders userId={} page={} size={} status={}", userId, page, size, status);
        return orderService.getOrders(userId, page, size, status, startDate, endDate);
    }

    @GetMapping("/{orderId}")
    public OrderDetail getOrderById(Authentication authentication, @PathVariable String orderId) {
        String userId = authentication.getName();
        log.info("OrderController::getOrderById userId={} orderId={}", userId, orderId);
        return orderService.getOrderById(userId, orderId);
    }

    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancelOrder(Authentication authentication,
                                     @PathVariable String orderId,
                                     @Valid @RequestBody CancelOrderRequest request) {
        String userId = authentication.getName();
        log.info("OrderController::cancelOrder userId={} orderId={} reason={}", userId, orderId, request.getReason());
        return orderService.cancelOrder(userId, orderId, request);
    }

    @GetMapping("/{orderId}/tracking")
    public OrderTracking getOrderTracking(Authentication authentication, @PathVariable String orderId) {
        String userId = authentication.getName();
        log.info("OrderController::getOrderTracking userId={} orderId={}", userId, orderId);
        return orderService.getOrderTracking(userId, orderId);
    }
}
