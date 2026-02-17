package com.ecommerce.checkoutservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CalculateTotalRequest {
    @NotBlank(message = "shippingAddressId is required")
    private String shippingAddressId;
    private String shippingMethodId;
    private String couponCode;
}
