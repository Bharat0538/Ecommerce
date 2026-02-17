package com.ecommerce.cartservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartValidationResponse {
    private boolean valid;
    private List<String> issues;
    private Integer totalItems;
    private BigDecimal subtotal;
    private String currency;
}
