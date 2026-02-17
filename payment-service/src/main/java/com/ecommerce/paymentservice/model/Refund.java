package com.ecommerce.paymentservice.model;

import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
public class Refund {
    private String refundId;
    private String orderId;
    private String transactionId;
    private String userId;
    private BigDecimal refundAmount;
    private RefundReason refundReason;
    private String refundMethod;
    private RefundStatus status;
    private String notes;
    private String processedBy;
    private OffsetDateTime createdAt;
    private OffsetDateTime processedAt;
}
