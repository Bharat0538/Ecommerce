package com.example.inventoryservice.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(name = "app.events.kafka.enabled", havingValue = "true")
public class InventoryEventProducer {

    private static final Logger log = LoggerFactory.getLogger(InventoryEventProducer.class);
    private static final String INVENTORY_RESERVATION_COMPLETED_TOPIC = "inventory.reservation.completed.v1";
    private static final String INVENTORY_RESERVATION_FAILED_TOPIC = "inventory.reservation.failed.v1";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public InventoryEventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendReservationCompleted(String orderId, String reservationId) {
        String trxId = currentTrxId();
        String subTrxId = generateId("sub");

        ReservationSuccessEvent event = new ReservationSuccessEvent(orderId, reservationId);
        event.setTrxId(trxId);
        event.setParentTrxId(trxId);
        event.setSubTrxId(subTrxId);

        log.info("ASYNC_OUTGOING service=inventory-service topic={} trxId={} subTrxId={} orderId={} reservationId={}",
                INVENTORY_RESERVATION_COMPLETED_TOPIC, trxId, subTrxId, orderId, reservationId);

        kafkaTemplate.send(INVENTORY_RESERVATION_COMPLETED_TOPIC, event).whenComplete((result, ex) -> {
            if (ex != null) {
                log.warn("ASYNC_OUTGOING_FAILED service=inventory-service topic={} trxId={} subTrxId={} orderId={} reason={}",
                        INVENTORY_RESERVATION_COMPLETED_TOPIC, trxId, subTrxId, orderId, ex.getMessage());
            } else {
                log.info("ASYNC_OUTGOING_SUCCESS service=inventory-service topic={} trxId={} subTrxId={} orderId={}",
                        INVENTORY_RESERVATION_COMPLETED_TOPIC, trxId, subTrxId, orderId);
            }
        });
    }

    public void sendReservationFailed(String orderId, String reason) {
        String trxId = currentTrxId();
        String subTrxId = generateId("sub");

        ReservationFailedEvent event = new ReservationFailedEvent(orderId, reason);
        event.setTrxId(trxId);
        event.setParentTrxId(trxId);
        event.setSubTrxId(subTrxId);

        log.info("ASYNC_OUTGOING service=inventory-service topic={} trxId={} subTrxId={} orderId={}",
                INVENTORY_RESERVATION_FAILED_TOPIC, trxId, subTrxId, orderId);

        kafkaTemplate.send(INVENTORY_RESERVATION_FAILED_TOPIC, event).whenComplete((result, ex) -> {
            if (ex != null) {
                log.warn("ASYNC_OUTGOING_FAILED service=inventory-service topic={} trxId={} subTrxId={} orderId={} reason={}",
                        INVENTORY_RESERVATION_FAILED_TOPIC, trxId, subTrxId, orderId, ex.getMessage());
            } else {
                log.info("ASYNC_OUTGOING_SUCCESS service=inventory-service topic={} trxId={} subTrxId={} orderId={}",
                        INVENTORY_RESERVATION_FAILED_TOPIC, trxId, subTrxId, orderId);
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
