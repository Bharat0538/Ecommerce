package com.example.catalogservice.event;

import com.example.catalogservice.model.Product;

public interface ProductEventPublisher {
    void publishProductCreated(Product product);
    void publishProductUpdated(Product product);
    void publishProductDeleted(Product product);
}
