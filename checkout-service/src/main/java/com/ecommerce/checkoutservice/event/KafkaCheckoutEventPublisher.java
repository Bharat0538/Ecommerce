package com.ecommerce.checkoutservice.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(name = "app.events.kafka.enabled", havingValue = "true")
public class KafkaCheckoutEventPublisher implements CheckoutEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaCheckoutEventPublisher.class);
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KafkaCheckoutEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publishOrderPlaced(Map<String, Object> payload) {
        String trxId = currentTrxId();
        String subTrxId = generateId("sub");
        payload.put("trxId", trxId);
        payload.put("parentTrxId", trxId);
        payload.put("subTrxId", subTrxId);
        String orderId = String.valueOf(payload.get("orderId"));

        log.info("ASYNC_OUTGOING service=checkout-service topic=order-placed trxId={} subTrxId={} orderId={}",
                trxId, subTrxId, orderId);

        kafkaTemplate.send("order-placed", payload).whenComplete((result, ex) -> {
            if (ex != null) {
                log.warn("ASYNC_OUTGOING_FAILED service=checkout-service topic=order-placed trxId={} subTrxId={} orderId={} reason={}",
                        trxId, subTrxId, orderId, ex.getMessage());
            } else {
                log.info("ASYNC_OUTGOING_SUCCESS service=checkout-service topic=order-placed trxId={} subTrxId={} orderId={}",
                        trxId, subTrxId, orderId);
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
