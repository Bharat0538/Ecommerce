package com.ecommerce.cartservice.event;

import com.ecommerce.cartservice.model.Cart;
import com.ecommerce.cartservice.model.CartItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(name = "app.events.kafka.enabled", havingValue = "true")
public class KafkaCartEventPublisher implements CartEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaCartEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KafkaCartEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publishCartUpdated(Cart cart, String action, CartItem item) {
        String trxId = currentTrxId();
        String subTrxId = generateId("sub");

        Map<String, Object> payload = new HashMap<>();
        payload.put("eventId", UUID.randomUUID().toString());
        payload.put("eventType", "CART_UPDATED");
        payload.put("timestamp", System.currentTimeMillis());
        payload.put("trxId", trxId);
        payload.put("parentTrxId", trxId);
        payload.put("subTrxId", subTrxId);

        Map<String, Object> cartPayload = new HashMap<>();
        cartPayload.put("cartId", cart.getCartId());
        cartPayload.put("userId", cart.getUserId());
        cartPayload.put("action", action);
        cartPayload.put("productId", item == null ? null : item.getProductId());
        cartPayload.put("sku", item == null ? null : item.getSku());
        cartPayload.put("quantity", item == null ? null : item.getQuantity());
        cartPayload.put("totalItems", cart.getTotalItems());
        cartPayload.put("subtotal", cart.getSubtotal());
        cartPayload.put("currency", cart.getCurrency());
        payload.put("payload", cartPayload);

        log.info("ASYNC_OUTGOING service=cart-service topic=cart-updated trxId={} subTrxId={} cartId={} action={}",
                trxId, subTrxId, cart.getCartId(), action);

        kafkaTemplate.send("cart-updated", payload).whenComplete((result, ex) -> {
            if (ex != null) {
                log.warn("ASYNC_OUTGOING_FAILED service=cart-service topic=cart-updated trxId={} subTrxId={} cartId={} reason={}",
                        trxId, subTrxId, cart.getCartId(), ex.getMessage());
            } else {
                log.info("ASYNC_OUTGOING_SUCCESS service=cart-service topic=cart-updated trxId={} subTrxId={} cartId={}",
                        trxId, subTrxId, cart.getCartId());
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
