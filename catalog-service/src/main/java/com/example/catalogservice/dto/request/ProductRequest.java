package com.example.catalogservice.dto.request;

import com.example.catalogservice.model.ProductStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ProductRequest {

    @NotBlank(message = "SKU cannot be blank")
    @Size(max = 100, message = "SKU must be less than 100 characters")
    private String sku;

    @NotBlank(message = "Product name cannot be blank")
    @Size(max = 255, message = "Name must be less than 255 characters")
    private String name;

    @Size(max = 500, message = "Short description must be less than 500 characters")
    private String shortDescription;

    private String longDescription;

    private String categoryId;

    private String brandId;

    private ProductStatus status = ProductStatus.ACTIVE;

    private Map<String, Object> attributes;

    private List<Map<String, Object>> media;

    private Map<String, Object> metadata;
}
