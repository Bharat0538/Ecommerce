package com.example.inventoryservice.event;

import com.example.inventoryservice.service.InventoryService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(name = "app.events.kafka.enabled", havingValue = "true")
public class OrderCancellationEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderCancellationEventListener.class);

    private final ObjectMapper objectMapper;
    private final InventoryService inventoryService;

    public OrderCancellationEventListener(ObjectMapper objectMapper,
                                          InventoryService inventoryService) {
        this.objectMapper = objectMapper;
        this.inventoryService = inventoryService;
    }

    @KafkaListener(topics = "order-cancelled", groupId = "inventory-service", containerFactory = "kafkaListenerContainerFactory")
    public void handleOrderCancelled(String message) {
        process(message, "order-cancelled");
    }

    @KafkaListener(topics = "refund-completed", groupId = "inventory-service", containerFactory = "kafkaListenerContainerFactory")
    public void handleRefundCompleted(String message) {
        process(message, "refund-completed");
    }

    private void process(String message, String topic) {
        Map<String, Object> event;
        try {
            event = objectMapper.readValue(message, new TypeReference<>() {});
        } catch (Exception ex) {
            log.warn("ASYNC_INCOMING_FAILED service=inventory-service topic={} reason=unparseable-json message={}", topic, ex.getMessage());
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
            if (orderId == null || orderId.isBlank()) {
                log.warn("ASYNC_INCOMING_FAILED service=inventory-service topic={} trxId={} subTrxId={} reason=missing-orderId",
                        topic, trxId, subTrxId);
                return;
            }

            String reason = valueAsString(event.get("reason"));
            if (reason == null || reason.isBlank()) {
                reason = "auto-release from " + topic;
            }

            log.info("ASYNC_INCOMING service=inventory-service topic={} trxId={} subTrxId={} orderId={}",
                    topic, trxId, subTrxId, orderId);

            int released = inventoryService.releaseByOrderId(orderId, reason);
            log.info("ASYNC_INCOMING_SUCCESS service=inventory-service topic={} trxId={} subTrxId={} orderId={} released={}",
                    topic, trxId, subTrxId, orderId, released);
        } catch (Exception ex) {
            log.warn("ASYNC_INCOMING_FAILED service=inventory-service topic={} trxId={} subTrxId={} reason={}",
                    topic, trxId, subTrxId, ex.getMessage());
        } finally {
            MDC.remove("trxId");
            MDC.remove("parentTrxId");
            MDC.remove("subTrxId");
        }
    }

    private String valueAsString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String generateId(String prefix) {
        return prefix + "-" + System.currentTimeMillis() + "-" + ThreadLocalRandom.current().nextInt(100000);
    }
}
