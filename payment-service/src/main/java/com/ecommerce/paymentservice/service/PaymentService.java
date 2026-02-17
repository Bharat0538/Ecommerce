package com.ecommerce.paymentservice.service;

import com.ecommerce.paymentservice.dto.request.ProcessPaymentRequest;
import com.ecommerce.paymentservice.dto.request.RefundRequest;
import com.ecommerce.paymentservice.dto.response.PaymentTransactionResponse;
import com.ecommerce.paymentservice.dto.response.RefundResponse;

import java.util.List;

public interface PaymentService {
    PaymentTransactionResponse processPayment(String userId, ProcessPaymentRequest request);

    PaymentTransactionResponse getTransaction(String userId, String transactionId);

    List<PaymentTransactionResponse> getTransactionsByOrder(String userId, String orderId);

    RefundResponse refund(String userId, RefundRequest request);

    RefundResponse getRefund(String userId, String refundId);
}
