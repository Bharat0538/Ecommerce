package com.ecommerce.paymentservice.store;

import com.ecommerce.paymentservice.model.PaymentTransaction;
import com.ecommerce.paymentservice.model.Refund;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
@Primary
public class InMemoryPaymentStore implements PaymentStore {

    private final ConcurrentMap<String, PaymentTransaction> transactions = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Refund> refunds = new ConcurrentHashMap<>();

    @Override
    public PaymentTransaction saveTransaction(PaymentTransaction transaction) {
        transactions.put(transaction.getTransactionId(), transaction);
        return transaction;
    }

    @Override
    public Optional<PaymentTransaction> findTransactionById(String transactionId) {
        return Optional.ofNullable(transactions.get(transactionId));
    }

    @Override
    public List<PaymentTransaction> findTransactionsByOrderId(String orderId) {
        List<PaymentTransaction> result = new ArrayList<>();
        for (PaymentTransaction tx : transactions.values()) {
            if (orderId.equals(tx.getOrderId())) {
                result.add(tx);
            }
        }
        result.sort(Comparator.comparing(PaymentTransaction::getCreatedAt).reversed());
        return result;
    }

    @Override
    public Refund saveRefund(Refund refund) {
        refunds.put(refund.getRefundId(), refund);
        return refund;
    }

    @Override
    public Optional<Refund> findRefundById(String refundId) {
        return Optional.ofNullable(refunds.get(refundId));
    }

    @Override
    public List<Refund> findRefundsByTransactionId(String transactionId) {
        List<Refund> result = new ArrayList<>();
        for (Refund refund : refunds.values()) {
            if (transactionId.equals(refund.getTransactionId())) {
                result.add(refund);
            }
        }
        result.sort(Comparator.comparing(Refund::getCreatedAt).reversed());
        return result;
    }
}
