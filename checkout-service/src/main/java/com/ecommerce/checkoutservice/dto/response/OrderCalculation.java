package com.ecommerce.checkoutservice.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
public class OrderCalculation {
    private BigDecimal subtotal;
    private BigDecimal shippingCost;
    private BigDecimal taxAmount;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    private String currency;
    private Map<String, Object> breakdown;
}
