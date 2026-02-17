package com.ecommerce.checkoutservice.client;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class CartResponse {
    private String cartId;
    private String userId;
    private List<Map<String, Object>> items;
    private BigDecimal subtotal;
    private Integer totalItems;
    private String currency;
}
