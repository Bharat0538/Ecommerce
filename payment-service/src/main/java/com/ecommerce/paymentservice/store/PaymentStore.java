package com.ecommerce.paymentservice.store;

import com.ecommerce.paymentservice.model.PaymentTransaction;
import com.ecommerce.paymentservice.model.Refund;

import java.util.List;
import java.util.Optional;

public interface PaymentStore {
    PaymentTransaction saveTransaction(PaymentTransaction transaction);

    Optional<PaymentTransaction> findTransactionById(String transactionId);

    List<PaymentTransaction> findTransactionsByOrderId(String orderId);

    Refund saveRefund(Refund refund);

    Optional<Refund> findRefundById(String refundId);

    List<Refund> findRefundsByTransactionId(String transactionId);
}
