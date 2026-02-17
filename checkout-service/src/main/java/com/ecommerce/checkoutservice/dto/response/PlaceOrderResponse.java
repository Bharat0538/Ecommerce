package com.ecommerce.checkoutservice.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class PlaceOrderResponse {
    private String orderId;
    private String orderNumber;
    private String status;
    private String paymentStatus;
    private BigDecimal totalAmount;
    private LocalDate estimatedDelivery;
    private String trackingUrl;
}
