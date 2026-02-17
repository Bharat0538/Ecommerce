package com.ecommerce.userservice.event;

import com.ecommerce.userservice.model.User;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(UserEventPublisher.class)
public class NoOpUserEventPublisher implements UserEventPublisher {
    @Override
    public void publishUserRegistered(User user) {
        // Intentionally no-op for local/dev when Kafka is disabled.
    }
}
