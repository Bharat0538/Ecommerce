package com.example.catalogservice.dto.response;

import com.example.catalogservice.model.ProductStatus;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Data
public class ProductResponse {

    private String id;
    private String sku;
    private String name;
    private String shortDescription;
    private String longDescription;
    private String categoryId;
    private String brandId;
    private ProductStatus status;
    private Long version;
    private List<ProductPriceResponse> prices;
    private Map<String, Object> attributes;
    private List<Map<String, Object>> media;
    private Map<String, Object> metadata;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
