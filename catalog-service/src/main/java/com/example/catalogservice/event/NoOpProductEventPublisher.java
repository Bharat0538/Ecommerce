package com.example.catalogservice.event;

import com.example.catalogservice.model.Product;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(ProductEventPublisher.class)
public class NoOpProductEventPublisher implements ProductEventPublisher {
    @Override
    public void publishProductCreated(Product product) {
    }

    @Override
    public void publishProductUpdated(Product product) {
    }

    @Override
    public void publishProductDeleted(Product product) {
    }
}
