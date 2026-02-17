package com.ecommerce.paymentservice.service;

import com.ecommerce.paymentservice.dto.request.ProcessPaymentRequest;
import com.ecommerce.paymentservice.dto.request.RefundRequest;
import com.ecommerce.paymentservice.dto.response.PaymentTransactionResponse;
import com.ecommerce.paymentservice.dto.response.RefundResponse;
import com.ecommerce.paymentservice.event.PaymentEventPublisher;
import com.ecommerce.paymentservice.exception.PaymentProcessingException;
import com.ecommerce.paymentservice.exception.RefundNotFoundException;
import com.ecommerce.paymentservice.exception.TransactionNotFoundException;
import com.ecommerce.paymentservice.model.PaymentTransaction;
import com.ecommerce.paymentservice.model.PaymentTransactionStatus;
import com.ecommerce.paymentservice.model.Refund;
import com.ecommerce.paymentservice.model.RefundStatus;
import com.ecommerce.paymentservice.store.PaymentStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PaymentServiceImpl implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);

    private final PaymentStore paymentStore;
    private final PaymentEventPublisher paymentEventPublisher;

    public PaymentServiceImpl(PaymentStore paymentStore,
                              @Autowired(required = false) PaymentEventPublisher paymentEventPublisher) {
        this.paymentStore = paymentStore;
        this.paymentEventPublisher = paymentEventPublisher;
    }

    @Override
    public PaymentTransactionResponse processPayment(String userId, ProcessPaymentRequest request) {
        log.info("PaymentServiceImpl::processPayment userId={} orderId={} amount={} method={}",
                userId, request.getOrderId(), request.getAmount(), request.getPaymentMethod());

        PaymentTransaction tx = new PaymentTransaction();
        tx.setTransactionId("txn-" + UUID.randomUUID());
        tx.setOrderId(request.getOrderId());
        tx.setUserId(userId);
        tx.setPaymentMethod(request.getPaymentMethod());
        tx.setAmount(request.getAmount().setScale(2, RoundingMode.HALF_UP));
        tx.setCurrency(request.getCurrency().toUpperCase(Locale.ROOT));
        tx.setStatus(PaymentTransactionStatus.PROCESSING);
        tx.setGatewayName(resolveGatewayName(request));
        tx.setCreatedAt(OffsetDateTime.now());

        paymentStore.saveTransaction(tx);
        publishInitiated(tx);

        if (isFailure(request.getPaymentDetails())) {
            tx.setStatus(PaymentTransactionStatus.FAILED);
            tx.setFailureReason("Payment authorization failed");
            tx.setProcessedAt(OffsetDateTime.now());
            tx.setGatewayResponse(Map.of("approved", false, "message", tx.getFailureReason()));
            paymentStore.saveTransaction(tx);
            publishFailed(tx);
            throw new PaymentProcessingException(tx.getFailureReason());
        }

        tx.setStatus(PaymentTransactionStatus.SUCCESS);
        tx.setGatewayTransactionId("gw-" + UUID.randomUUID());
        tx.setProcessedAt(OffsetDateTime.now());
        tx.setGatewayResponse(successGatewayResponse(tx));

        paymentStore.saveTransaction(tx);
        publishCompleted(tx);

        log.info("PaymentServiceImpl::processPayment completed transactionId={} status={} gatewayTxId={}",
                tx.getTransactionId(), tx.getStatus(), tx.getGatewayTransactionId());
        return toTransactionResponse(tx);
    }

    @Override
    public PaymentTransactionResponse getTransaction(String userId, String transactionId) {
        log.info("PaymentServiceImpl::getTransaction userId={} transactionId={}", userId, transactionId);
        PaymentTransaction tx = paymentStore.findTransactionById(transactionId)
                .filter(p -> userId.equals(p.getUserId()))
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));
        return toTransactionResponse(tx);
    }

    @Override
    public List<PaymentTransactionResponse> getTransactionsByOrder(String userId, String orderId) {
        log.info("PaymentServiceImpl::getTransactionsByOrder userId={} orderId={}", userId, orderId);
        return paymentStore.findTransactionsByOrderId(orderId).stream()
                .filter(tx -> userId.equals(tx.getUserId()))
                .map(this::toTransactionResponse)
                .collect(Collectors.toList());
    }

    @Override
    public RefundResponse refund(String userId, RefundRequest request) {
        log.info("PaymentServiceImpl::refund userId={} orderId={} transactionId={} amount={}",
                userId, request.getOrderId(), request.getTransactionId(), request.getRefundAmount());

        PaymentTransaction tx = paymentStore.findTransactionById(request.getTransactionId())
                .filter(p -> userId.equals(p.getUserId()))
                .orElseThrow(() -> new TransactionNotFoundException(request.getTransactionId()));

        if (!request.getOrderId().equals(tx.getOrderId())) {
            throw new PaymentProcessingException("Transaction does not belong to provided orderId");
        }
        if (tx.getStatus() != PaymentTransactionStatus.SUCCESS && tx.getStatus() != PaymentTransactionStatus.REFUNDED) {
            throw new PaymentProcessingException("Refund not allowed for transaction status: " + tx.getStatus());
        }

        BigDecimal alreadyRefunded = paymentStore.findRefundsByTransactionId(tx.getTransactionId()).stream()
                .map(Refund::getRefundAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remaining = tx.getAmount().subtract(alreadyRefunded);
        if (request.getRefundAmount().compareTo(remaining) > 0) {
            throw new PaymentProcessingException("Refund amount exceeds remaining refundable amount: " + remaining);
        }

        Refund refund = new Refund();
        refund.setRefundId("ref-" + UUID.randomUUID());
        refund.setOrderId(request.getOrderId());
        refund.setTransactionId(tx.getTransactionId());
        refund.setUserId(userId);
        refund.setRefundAmount(request.getRefundAmount().setScale(2, RoundingMode.HALF_UP));
        refund.setRefundReason(request.getReason());
        refund.setRefundMethod(tx.getPaymentMethod().name());
        refund.setStatus(RefundStatus.COMPLETED);
        refund.setNotes(request.getNotes());
        refund.setProcessedBy(userId);
        refund.setCreatedAt(OffsetDateTime.now());
        refund.setProcessedAt(OffsetDateTime.now());

        paymentStore.saveRefund(refund);
        publishRefundInitiated(refund);
        publishRefundCompleted(refund);

        BigDecimal updatedRefunded = alreadyRefunded.add(refund.getRefundAmount());
        if (updatedRefunded.compareTo(tx.getAmount()) >= 0) {
            tx.setStatus(PaymentTransactionStatus.REFUNDED);
            paymentStore.saveTransaction(tx);
        }

        log.info("PaymentServiceImpl::refund completed refundId={} amount={} transactionStatus={}",
                refund.getRefundId(), refund.getRefundAmount(), tx.getStatus());
        return toRefundResponse(refund);
    }

    @Override
    public RefundResponse getRefund(String userId, String refundId) {
        log.info("PaymentServiceImpl::getRefund userId={} refundId={}", userId, refundId);
        Refund refund = paymentStore.findRefundById(refundId)
                .filter(r -> userId.equals(r.getUserId()))
                .orElseThrow(() -> new RefundNotFoundException(refundId));
        return toRefundResponse(refund);
    }

    private boolean isFailure(Map<String, Object> paymentDetails) {
        if (paymentDetails == null || paymentDetails.isEmpty()) {
            return false;
        }
        Object cardToken = paymentDetails.get("cardToken");
        Object token = paymentDetails.get("token");
        return "FAIL".equalsIgnoreCase(String.valueOf(cardToken)) || "FAIL".equalsIgnoreCase(String.valueOf(token));
    }

    private String resolveGatewayName(ProcessPaymentRequest request) {
        return switch (request.getPaymentMethod()) {
            case CREDIT_CARD, DEBIT_CARD -> "Stripe";
            case UPI, NET_BANKING, WALLET -> "Razorpay";
            case PAYPAL -> "PayPal";
            case COD -> "COD";
            case STRIPE -> "Stripe";
        };
    }

    private Map<String, Object> successGatewayResponse(PaymentTransaction tx) {
        Map<String, Object> response = new HashMap<>();
        response.put("approved", true);
        response.put("status", "SUCCESS");
        response.put("gatewayTransactionId", tx.getGatewayTransactionId());
        return response;
    }

    private PaymentTransactionResponse toTransactionResponse(PaymentTransaction tx) {
        PaymentTransactionResponse response = new PaymentTransactionResponse();
        response.setTransactionId(tx.getTransactionId());
        response.setOrderId(tx.getOrderId());
        response.setUserId(tx.getUserId());
        response.setAmount(tx.getAmount());
        response.setCurrency(tx.getCurrency());
        response.setPaymentMethod(tx.getPaymentMethod());
        response.setStatus(tx.getStatus());
        response.setGatewayName(tx.getGatewayName());
        response.setGatewayTransactionId(tx.getGatewayTransactionId());
        response.setGatewayResponse(tx.getGatewayResponse());
        response.setFailureReason(tx.getFailureReason());
        response.setCreatedAt(tx.getCreatedAt());
        response.setProcessedAt(tx.getProcessedAt());
        return response;
    }

    private RefundResponse toRefundResponse(Refund refund) {
        RefundResponse response = new RefundResponse();
        response.setRefundId(refund.getRefundId());
        response.setOrderId(refund.getOrderId());
        response.setTransactionId(refund.getTransactionId());
        response.setUserId(refund.getUserId());
        response.setRefundAmount(refund.getRefundAmount());
        response.setRefundReason(refund.getRefundReason());
        response.setRefundMethod(refund.getRefundMethod());
        response.setStatus(refund.getStatus());
        response.setNotes(refund.getNotes());
        response.setProcessedBy(refund.getProcessedBy());
        response.setCreatedAt(refund.getCreatedAt());
        response.setProcessedAt(refund.getProcessedAt());
        return response;
    }

    private void publishInitiated(PaymentTransaction tx) {
        if (paymentEventPublisher == null) {
            return;
        }
        try {
            paymentEventPublisher.publishPaymentInitiated(tx);
        } catch (Exception ex) {
            log.warn("PaymentServiceImpl::publishInitiated failed transactionId={} reason={}", tx.getTransactionId(), ex.getMessage());
        }
    }

    private void publishCompleted(PaymentTransaction tx) {
        if (paymentEventPublisher == null) {
            return;
        }
        try {
            paymentEventPublisher.publishPaymentCompleted(tx);
        } catch (Exception ex) {
            log.warn("PaymentServiceImpl::publishCompleted failed transactionId={} reason={}", tx.getTransactionId(), ex.getMessage());
        }
    }

    private void publishFailed(PaymentTransaction tx) {
        if (paymentEventPublisher == null) {
            return;
        }
        try {
            paymentEventPublisher.publishPaymentFailed(tx);
        } catch (Exception ex) {
            log.warn("PaymentServiceImpl::publishFailed failed transactionId={} reason={}", tx.getTransactionId(), ex.getMessage());
        }
    }

    private void publishRefundInitiated(Refund refund) {
        if (paymentEventPublisher == null) {
            return;
        }
        try {
            paymentEventPublisher.publishRefundInitiated(refund);
        } catch (Exception ex) {
            log.warn("PaymentServiceImpl::publishRefundInitiated failed refundId={} reason={}", refund.getRefundId(), ex.getMessage());
        }
    }

    private void publishRefundCompleted(Refund refund) {
        if (paymentEventPublisher == null) {
            return;
        }
        try {
            paymentEventPublisher.publishRefundCompleted(refund);
        } catch (Exception ex) {
            log.warn("PaymentServiceImpl::publishRefundCompleted failed refundId={} reason={}", refund.getRefundId(), ex.getMessage());
        }
    }
}
