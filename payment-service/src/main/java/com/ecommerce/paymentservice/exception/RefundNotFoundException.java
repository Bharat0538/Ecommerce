package com.ecommerce.paymentservice.exception;

import org.springframework.http.HttpStatus;

public class RefundNotFoundException extends PaymentBusinessException {
    public RefundNotFoundException(String refundId) {
        super(HttpStatus.NOT_FOUND, "Refund not found. refundId=" + refundId);
    }
}
