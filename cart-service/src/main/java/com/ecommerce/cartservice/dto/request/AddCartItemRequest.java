package com.ecommerce.cartservice.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AddCartItemRequest {

    @NotBlank(message = "productId is required")
    private String productId;

    @NotBlank(message = "sku is required")
    private String sku;

    @NotBlank(message = "productName is required")
    private String productName;

    @NotNull(message = "quantity is required")
    @Min(value = 1, message = "quantity must be at least 1")
    private Integer quantity;

    @NotNull(message = "unitPrice is required")
    @DecimalMin(value = "0.00", inclusive = false, message = "unitPrice must be > 0")
    private BigDecimal unitPrice;

    private String currency;
}
