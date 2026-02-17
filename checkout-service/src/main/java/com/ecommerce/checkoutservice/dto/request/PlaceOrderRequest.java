package com.ecommerce.checkoutservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

@Data
public class PlaceOrderRequest {
    @NotBlank(message = "shippingAddressId is required")
    private String shippingAddressId;
    private String billingAddressId;
    private Boolean sameAsShipping = true;
    private String shippingMethodId;
    @NotBlank(message = "paymentMethod is required")
    private String paymentMethod;
    @NotNull(message = "paymentDetails is required")
    private Map<String, Object> paymentDetails;
    private String couponCode;
    private String specialInstructions;
}
