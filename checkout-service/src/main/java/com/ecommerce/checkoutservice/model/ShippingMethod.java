package com.ecommerce.checkoutservice.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShippingMethod {
    private String methodId;
    private String name;
    private String description;
    private Integer estimatedDays;
    private BigDecimal cost;
}
