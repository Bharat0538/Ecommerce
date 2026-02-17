package com.ecommerce.paymentservice.event;

import com.ecommerce.paymentservice.model.PaymentTransaction;
import com.ecommerce.paymentservice.model.Refund;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Component
@Primary
@ConditionalOnProperty(name = "app.events.kafka.enabled", havingValue = "true")
public class KafkaPaymentEventPublisher implements PaymentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaPaymentEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KafkaPaymentEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publishPaymentInitiated(PaymentTransaction transaction) {
        send("payment-initiated", toPaymentMap("PAYMENT_INITIATED", transaction));
    }

    @Override
    public void publishPaymentCompleted(PaymentTransaction transaction) {
        send("payment-completed", toPaymentMap("PAYMENT_COMPLETED", transaction));
    }

    @Override
    public void publishPaymentFailed(PaymentTransaction transaction) {
        send("payment-failed", toPaymentMap("PAYMENT_FAILED", transaction));
    }

    @Override
    public void publishRefundInitiated(Refund refund) {
        send("refund-initiated", toRefundMap("REFUND_INITIATED", refund));
    }

    @Override
    public void publishRefundCompleted(Refund refund) {
        send("refund-completed", toRefundMap("REFUND_COMPLETED", refund));
    }

    private Map<String, Object> toPaymentMap(String eventType, PaymentTransaction transaction) {
        String trxId = currentTrxId();
        String subTrxId = generateId("sub");

        Map<String, Object> event = new HashMap<>();
        event.put("eventType", eventType);
        event.put("timestamp", System.currentTimeMillis());
        event.put("trxId", trxId);
        event.put("parentTrxId", trxId);
        event.put("subTrxId", subTrxId);
        event.put("transactionId", transaction.getTransactionId());
        event.put("orderId", transaction.getOrderId());
        event.put("userId", transaction.getUserId());
        event.put("amount", transaction.getAmount());
        event.put("currency", transaction.getCurrency());
        event.put("paymentMethod", String.valueOf(transaction.getPaymentMethod()));
        event.put("status", String.valueOf(transaction.getStatus()));
        event.put("gatewayName", transaction.getGatewayName());
        event.put("failureReason", transaction.getFailureReason());
        return event;
    }

    private Map<String, Object> toRefundMap(String eventType, Refund refund) {
        String trxId = currentTrxId();
        String subTrxId = generateId("sub");

        Map<String, Object> event = new HashMap<>();
        event.put("eventType", eventType);
        event.put("timestamp", System.currentTimeMillis());
        event.put("trxId", trxId);
        event.put("parentTrxId", trxId);
        event.put("subTrxId", subTrxId);
        event.put("refundId", refund.getRefundId());
        event.put("orderId", refund.getOrderId());
        event.put("transactionId", refund.getTransactionId());
        event.put("userId", refund.getUserId());
        event.put("refundAmount", refund.getRefundAmount());
        event.put("reason", String.valueOf(refund.getRefundReason()));
        event.put("status", String.valueOf(refund.getStatus()));
        return event;
    }

    private void send(String topic, Map<String, Object> payload) {
        String trxId = String.valueOf(payload.get("trxId"));
        String subTrxId = String.valueOf(payload.get("subTrxId"));
        String eventType = String.valueOf(payload.get("eventType"));

        log.info("ASYNC_OUTGOING service=payment-service topic={} trxId={} subTrxId={} eventType={}",
                topic, trxId, subTrxId, eventType);

        kafkaTemplate.send(topic, payload).whenComplete((result, ex) -> {
            if (ex != null) {
                log.warn("ASYNC_OUTGOING_FAILED service=payment-service topic={} trxId={} subTrxId={} eventType={} reason={}",
                        topic, trxId, subTrxId, eventType, ex.getMessage());
            } else {
                log.info("ASYNC_OUTGOING_SUCCESS service=payment-service topic={} trxId={} subTrxId={} eventType={}",
                        topic, trxId, subTrxId, eventType);
            }
        });
    }

    private String currentTrxId() {
        String trxId = MDC.get("trxId");
        return (trxId == null || trxId.isBlank()) ? generateId("trx") : trxId;
    }

    private String generateId(String prefix) {
        return prefix + "-" + System.currentTimeMillis() + "-" + ThreadLocalRandom.current().nextInt(100000);
    }
}
