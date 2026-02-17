package com.ecommerce.cartservice.model;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CartItem {
    private String itemId;
    private String productId;
    private String sku;
    private String productName;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal lineTotal;
}
