package com.ecommerce.paymentservice.dto.response;

import com.ecommerce.paymentservice.model.PaymentMethod;
import com.ecommerce.paymentservice.model.PaymentTransactionStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

@Data
public class PaymentTransactionResponse {
    private String transactionId;
    private String orderId;
    private String userId;
    private BigDecimal amount;
    private String currency;
    private PaymentMethod paymentMethod;
    private PaymentTransactionStatus status;
    private String gatewayName;
    private String gatewayTransactionId;
    private Map<String, Object> gatewayResponse;
    private String failureReason;
    private OffsetDateTime createdAt;
    private OffsetDateTime processedAt;
}
