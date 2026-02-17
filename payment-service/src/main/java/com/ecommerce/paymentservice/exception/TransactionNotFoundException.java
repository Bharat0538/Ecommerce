package com.ecommerce.paymentservice.exception;

import org.springframework.http.HttpStatus;

public class TransactionNotFoundException extends PaymentBusinessException {
    public TransactionNotFoundException(String transactionId) {
        super(HttpStatus.NOT_FOUND, "Transaction not found. transactionId=" + transactionId);
    }
}
