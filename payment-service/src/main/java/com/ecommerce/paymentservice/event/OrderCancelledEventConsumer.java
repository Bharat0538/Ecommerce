package com.ecommerce.paymentservice.event;

import com.ecommerce.paymentservice.model.PaymentTransaction;
import com.ecommerce.paymentservice.model.PaymentTransactionStatus;
import com.ecommerce.paymentservice.model.Refund;
import com.ecommerce.paymentservice.model.RefundReason;
import com.ecommerce.paymentservice.model.RefundStatus;
import com.ecommerce.paymentservice.store.PaymentStore;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(name = "app.events.kafka.enabled", havingValue = "true")
public class OrderCancelledEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderCancelledEventConsumer.class);

    private final ObjectMapper objectMapper;
    private final PaymentStore paymentStore;
    private final PaymentEventPublisher paymentEventPublisher;

    public OrderCancelledEventConsumer(ObjectMapper objectMapper,
                                       PaymentStore paymentStore,
                                       @Autowired(required = false) PaymentEventPublisher paymentEventPublisher) {
        this.objectMapper = objectMapper;
        this.paymentStore = paymentStore;
        this.paymentEventPublisher = paymentEventPublisher;
    }

    @KafkaListener(topics = "order-cancelled", groupId = "payment-service")
    public void handleOrderCancelled(String message) {
        Map<String, Object> event;
        try {
            event = objectMapper.readValue(message, new TypeReference<>() {});
        } catch (Exception ex) {
            log.warn("ASYNC_INCOMING_FAILED service=payment-service topic=order-cancelled reason=unparseable-json message={}", ex.getMessage());
            return;
        }

        String trxId = valueAsString(event.get("trxId"));
        if (trxId == null || trxId.isBlank()) {
            trxId = generateId("trx");
        }
        String subTrxId = generateId("sub");
        MDC.put("trxId", trxId);
        MDC.put("parentTrxId", valueAsString(event.get("parentTrxId")));
        MDC.put("subTrxId", subTrxId);

        try {
            String orderId = valueAsString(event.get("orderId"));
            String userId = nonBlank(valueAsString(event.get("userId")), "system");
            if (orderId == null || orderId.isBlank()) {
                log.warn("ASYNC_INCOMING_FAILED service=payment-service topic=order-cancelled trxId={} subTrxId={} reason=missing-orderId",
                        trxId, subTrxId);
                return;
            }

            log.info("ASYNC_INCOMING service=payment-service topic=order-cancelled trxId={} subTrxId={} orderId={}",
                    trxId, subTrxId, orderId);

            List<PaymentTransaction> candidates = paymentStore.findTransactionsByOrderId(orderId).stream()
                    .filter(tx -> tx.getStatus() == PaymentTransactionStatus.SUCCESS || tx.getStatus() == PaymentTransactionStatus.REFUNDED)
                    .sorted(Comparator.comparing(PaymentTransaction::getCreatedAt).reversed())
                    .toList();

            if (candidates.isEmpty()) {
                log.info("ASYNC_INCOMING_SUCCESS service=payment-service topic=order-cancelled trxId={} subTrxId={} orderId={} action=no-success-transaction",
                        trxId, subTrxId, orderId);
                return;
            }

            int createdRefunds = 0;
            for (PaymentTransaction tx : candidates) {
                BigDecimal refunded = paymentStore.findRefundsByTransactionId(tx.getTransactionId()).stream()
                        .map(Refund::getRefundAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal remaining = tx.getAmount().subtract(refunded);
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                    tx.setStatus(PaymentTransactionStatus.REFUNDED);
                    paymentStore.saveTransaction(tx);
                    continue;
                }

                Refund refund = new Refund();
                refund.setRefundId("ref-" + UUID.randomUUID());
                refund.setOrderId(orderId);
                refund.setTransactionId(tx.getTransactionId());
                refund.setUserId(userId);
                refund.setRefundAmount(remaining.setScale(2, RoundingMode.HALF_UP));
                refund.setRefundReason(RefundReason.ORDER_CANCELLED);
                refund.setRefundMethod(tx.getPaymentMethod() == null ? "UNKNOWN" : tx.getPaymentMethod().name());
                refund.setStatus(RefundStatus.COMPLETED);
                refund.setNotes("Auto refund from order-cancelled event");
                refund.setProcessedBy("payment-service-consumer");
                refund.setCreatedAt(OffsetDateTime.now());
                refund.setProcessedAt(OffsetDateTime.now());

                paymentStore.saveRefund(refund);
                tx.setStatus(PaymentTransactionStatus.REFUNDED);
                paymentStore.saveTransaction(tx);
                publishRefundEvents(refund);
                createdRefunds++;
            }

            log.info("ASYNC_INCOMING_SUCCESS service=payment-service topic=order-cancelled trxId={} subTrxId={} orderId={} refundsCreated={}",
                    trxId, subTrxId, orderId, createdRefunds);
        } catch (Exception ex) {
            log.warn("ASYNC_INCOMING_FAILED service=payment-service topic=order-cancelled trxId={} subTrxId={} reason={}",
                    trxId, subTrxId, ex.getMessage());
        } finally {
            MDC.remove("trxId");
            MDC.remove("parentTrxId");
            MDC.remove("subTrxId");
        }
    }

    private void publishRefundEvents(Refund refund) {
        if (paymentEventPublisher == null) {
            return;
        }
        try {
            paymentEventPublisher.publishRefundInitiated(refund);
            paymentEventPublisher.publishRefundCompleted(refund);
        } catch (Exception ex) {
            log.warn("OrderCancelledEventConsumer::publishRefundEvents failed refundId={} reason={}",
                    refund.getRefundId(), ex.getMessage());
        }
    }

    private String nonBlank(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private String valueAsString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String generateId(String prefix) {
        return prefix + "-" + System.currentTimeMillis() + "-" + ThreadLocalRandom.current().nextInt(100000);
    }
}
