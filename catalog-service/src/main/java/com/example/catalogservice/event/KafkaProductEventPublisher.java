package com.example.catalogservice.event;

import com.example.catalogservice.model.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(name = "app.events.kafka.enabled", havingValue = "true")
public class KafkaProductEventPublisher implements ProductEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaProductEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KafkaProductEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publishProductCreated(Product product) {
        publish("product-created", "PRODUCT_CREATED", product);
    }

    @Override
    public void publishProductUpdated(Product product) {
        publish("product-updated", "PRODUCT_UPDATED", product);
    }

    @Override
    public void publishProductDeleted(Product product) {
        publish("product-deleted", "PRODUCT_DELETED", product);
    }

    private void publish(String topic, String eventType, Product product) {
        String trxId = currentTrxId();
        String subTrxId = generateId("sub");

        Map<String, Object> event = new HashMap<>();
        event.put("eventType", eventType);
        event.put("timestamp", System.currentTimeMillis());
        event.put("trxId", trxId);
        event.put("parentTrxId", trxId);
        event.put("subTrxId", subTrxId);
        event.put("productId", product.getId());
        event.put("sku", product.getSku());
        event.put("name", product.getName());
        event.put("categoryId", product.getCategoryId());
        event.put("status", product.getStatus() == null ? null : product.getStatus().name());

        log.info("ASYNC_OUTGOING service=catalog-service topic={} trxId={} subTrxId={} eventType={} productId={}",
                topic, trxId, subTrxId, eventType, product.getId());

        kafkaTemplate.send(topic, event).whenComplete((result, ex) -> {
            if (ex != null) {
                log.warn("ASYNC_OUTGOING_FAILED service=catalog-service topic={} trxId={} subTrxId={} eventType={} productId={} reason={}",
                        topic, trxId, subTrxId, eventType, product.getId(), ex.getMessage());
            } else {
                log.info("ASYNC_OUTGOING_SUCCESS service=catalog-service topic={} trxId={} subTrxId={} eventType={} productId={}",
                        topic, trxId, subTrxId, eventType, product.getId());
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
