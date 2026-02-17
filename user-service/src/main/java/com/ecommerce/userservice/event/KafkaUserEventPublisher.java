package com.ecommerce.userservice.event;

import com.ecommerce.userservice.model.User;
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
public class KafkaUserEventPublisher implements UserEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaUserEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KafkaUserEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publishUserRegistered(User user) {
        String trxId = currentTrxId();
        String subTrxId = generateId("sub");

        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "USER_REGISTERED");
        event.put("timestamp", System.currentTimeMillis());
        event.put("trxId", trxId);
        event.put("parentTrxId", trxId);
        event.put("subTrxId", subTrxId);
        event.put("userId", user.getUserId());
        event.put("email", user.getEmail());
        event.put("firstName", user.getFirstName());
        event.put("lastName", user.getLastName());

        log.info("ASYNC_OUTGOING service=user-service topic=user-registered trxId={} subTrxId={} eventType=USER_REGISTERED userId={}",
                trxId, subTrxId, user.getUserId());

        kafkaTemplate.send("user-registered", event).whenComplete((result, ex) -> {
            if (ex != null) {
                log.warn("ASYNC_OUTGOING_FAILED service=user-service topic=user-registered trxId={} subTrxId={} userId={} reason={}",
                        trxId, subTrxId, user.getUserId(), ex.getMessage());
            } else {
                log.info("ASYNC_OUTGOING_SUCCESS service=user-service topic=user-registered trxId={} subTrxId={} userId={}",
                        trxId, subTrxId, user.getUserId());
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
