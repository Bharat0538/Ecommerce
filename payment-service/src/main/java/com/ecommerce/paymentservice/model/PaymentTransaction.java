package com.ecommerce.paymentservice.model;

import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

@Data
public class PaymentTransaction {
    private String transactionId;
    private String orderId;
    private String userId;
    private PaymentMethod paymentMethod;
    private BigDecimal amount;
    private String currency;
    private PaymentTransactionStatus status;
    private String gatewayName;
    private String gatewayTransactionId;
    private Map<String, Object> gatewayResponse;
    private String failureReason;
    private OffsetDateTime createdAt;
    private OffsetDateTime processedAt;
}
