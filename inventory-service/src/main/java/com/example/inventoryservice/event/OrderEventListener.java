package com.example.inventoryservice.event;

import com.example.inventoryservice.dto.request.ReserveStockItemRequest;
import com.example.inventoryservice.dto.request.ReserveStockRequest;
import com.example.inventoryservice.service.InventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(name = "app.events.kafka.enabled", havingValue = "true")
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);
    private final InventoryService inventoryService;
    private final InventoryEventProducer inventoryEventProducer;

    public OrderEventListener(InventoryService inventoryService,
                              InventoryEventProducer inventoryEventProducer) {
        this.inventoryService = inventoryService;
        this.inventoryEventProducer = inventoryEventProducer;
    }

    @KafkaListener(topics = "order.created.v1", containerFactory = "orderCreatedKafkaListenerContainerFactory")
    public void handleOrderCreated(OrderCreatedEvent event) {
        String trxId = event.getTrxId() == null || event.getTrxId().isBlank()
                ? generateId("trx")
                : event.getTrxId();
        String subTrxId = generateId("sub");
        MDC.put("trxId", trxId);
        MDC.put("parentTrxId", event.getParentTrxId() == null ? trxId : event.getParentTrxId());
        MDC.put("subTrxId", subTrxId);

        log.info("ASYNC_INCOMING service=inventory-service topic=order.created.v1 trxId={} parentTrxId={} sourceSubTrxId={} orderId={}",
                trxId, event.getParentTrxId(), event.getSubTrxId(), event.getOrderId());
        try {
            ReserveStockRequest request = new ReserveStockRequest();
            request.setOrderId(event.getOrderId());
            request.setUserId(event.getUserId() == null ? "system" : event.getUserId());
            request.setExpiresInMinutes(10);
            List<ReserveStockItemRequest> items = event.getItems().stream().map(i -> {
                ReserveStockItemRequest req = new ReserveStockItemRequest();
                req.setProductId(i.getProductId());
                req.setQuantity(i.getQuantity());
                return req;
            }).toList();
            request.setItems(items);

            String reservationId = inventoryService.reserveStock(request).getReservationId();
            inventoryEventProducer.sendReservationCompleted(event.getOrderId(), reservationId);
            log.info("ASYNC_INCOMING_SUCCESS service=inventory-service topic=order.created.v1 trxId={} subTrxId={} orderId={} reservationId={}",
                    trxId, subTrxId, event.getOrderId(), reservationId);
        } catch (Exception e) {
            inventoryEventProducer.sendReservationFailed(event.getOrderId(), e.getMessage());
            log.warn("ASYNC_INCOMING_FAILED service=inventory-service topic=order.created.v1 trxId={} subTrxId={} orderId={} reason={}",
                    trxId, subTrxId, event.getOrderId(), e.getMessage());
        } finally {
            MDC.remove("trxId");
            MDC.remove("parentTrxId");
            MDC.remove("subTrxId");
        }
    }

    private String generateId(String prefix) {
        return prefix + "-" + System.currentTimeMillis() + "-" + ThreadLocalRandom.current().nextInt(100000);
    }
}
