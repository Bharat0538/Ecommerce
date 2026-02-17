package com.example.catalogservice.service;

import com.example.catalogservice.dto.request.ProductRequest;
import com.example.catalogservice.dto.response.ProductResponse;
import com.example.catalogservice.model.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

public interface ProductService {
    Page<ProductResponse> getProducts(String categoryId, String brandId, BigDecimal minPrice, BigDecimal maxPrice, ProductStatus status, String sort, Pageable pageable);
    Page<ProductResponse> searchProducts(String q, Pageable pageable);
    ProductResponse getProductById(String id);
    ProductResponse createProduct(ProductRequest productRequest);
    ProductResponse updateProduct(String id, ProductRequest productRequest);
    void deleteProduct(String id);
    List<ProductResponse> getProductVersions(String id);
}
