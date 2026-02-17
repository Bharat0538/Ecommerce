package com.ecommerce.orderservice.event;

import com.ecommerce.orderservice.model.OrderDetail;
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
public class KafkaOrderEventPublisher implements OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaOrderEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KafkaOrderEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publishOrderCancelled(OrderDetail order, String reason) {
        String trxId = currentTrxId();
        String subTrxId = generateId("sub");

        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "ORDER_CANCELLED");
        event.put("timestamp", System.currentTimeMillis());
        event.put("trxId", trxId);
        event.put("parentTrxId", trxId);
        event.put("subTrxId", subTrxId);
        event.put("orderId", order.getOrderId());
        event.put("orderNumber", order.getOrderNumber());
        event.put("userId", order.getUserId());
        event.put("status", String.valueOf(order.getStatus()));
        event.put("reason", reason);

        log.info("ASYNC_OUTGOING service=order-service topic=order-cancelled trxId={} subTrxId={} orderId={}",
                trxId, subTrxId, order.getOrderId());

        kafkaTemplate.send("order-cancelled", event).whenComplete((result, ex) -> {
            if (ex != null) {
                log.warn("ASYNC_OUTGOING_FAILED service=order-service topic=order-cancelled trxId={} subTrxId={} orderId={} reason={}",
                        trxId, subTrxId, order.getOrderId(), ex.getMessage());
            } else {
                log.info("ASYNC_OUTGOING_SUCCESS service=order-service topic=order-cancelled trxId={} subTrxId={} orderId={}",
                        trxId, subTrxId, order.getOrderId());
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
