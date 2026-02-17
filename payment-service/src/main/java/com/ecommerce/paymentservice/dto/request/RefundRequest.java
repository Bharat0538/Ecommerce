package com.ecommerce.paymentservice.dto.request;

import com.ecommerce.paymentservice.model.RefundReason;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RefundRequest {
    @NotBlank
    private String orderId;

    @NotBlank
    private String transactionId;

    @NotNull
    @DecimalMin(value = "0.01")
    private BigDecimal refundAmount;

    @NotNull
    private RefundReason reason;

    private String notes;
}
