package com.ecommerce.checkoutservice.model;

import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
public class CheckoutSession {
    private String sessionId;
    private String cartId;
    private List<Object> items;
    private List<String> availablePaymentMethods;
    private List<ShippingMethod> availableShippingMethods;
    private OffsetDateTime expiresAt;
}
