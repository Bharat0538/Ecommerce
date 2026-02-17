package com.example.catalogservice.repository;

import com.example.catalogservice.model.Product;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ProductRepository extends MongoRepository<Product, String> {
    List<Product> findByNameContainingIgnoreCase(String name);
    List<Product> findByShortDescriptionContainingIgnoreCase(String shortDescription);
    List<Product> findByLongDescriptionContainingIgnoreCase(String longDescription);
    List<Product> findBySkuContainingIgnoreCase(String sku);
}
