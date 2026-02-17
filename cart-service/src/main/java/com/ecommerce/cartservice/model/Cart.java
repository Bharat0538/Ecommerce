package com.ecommerce.cartservice.model;

import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
public class Cart {
    private String cartId;
    private String userId;
    private List<CartItem> items = new ArrayList<>();
    private BigDecimal subtotal = BigDecimal.ZERO;
    private Integer totalItems = 0;
    private String currency = "USD";
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public void ensureInitialized(String userId) {
        OffsetDateTime now = OffsetDateTime.now();
        if (cartId == null || cartId.isBlank()) {
            cartId = "cart-" + UUID.randomUUID();
        }
        if (this.userId == null || this.userId.isBlank()) {
            this.userId = userId;
        }
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
        if (items == null) {
            items = new ArrayList<>();
        }
        if (subtotal == null) {
            subtotal = BigDecimal.ZERO;
        }
        if (totalItems == null) {
            totalItems = 0;
        }
        if (currency == null || currency.isBlank()) {
            currency = "USD";
        }
    }
}
