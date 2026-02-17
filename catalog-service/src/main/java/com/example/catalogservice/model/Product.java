package com.example.catalogservice.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Data
@Document(collection = "products")
@CompoundIndexes({
        @CompoundIndex(name = "category_status_idx", def = "{'categoryId': 1, 'status': 1}"),
        @CompoundIndex(name = "created_at_idx", def = "{'createdAt': -1}")
})
public class Product {

    @Id
    private String id;

    @Indexed(unique = true)
    private String sku;

    @Indexed
    private String name;

    private String shortDescription;

    private String longDescription;

    @Indexed
    private String categoryId;

    private String brandId;

    private ProductStatus status = ProductStatus.ACTIVE;

    @Version
    private Long version;

    @JsonManagedReference
    private List<ProductPrice> prices = new ArrayList<>();

    private Map<String, Object> attributes;

    private List<Map<String, Object>> media;

    private Map<String, Object> metadata;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    public void touchForCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        if (Objects.isNull(this.createdAt)) {
            this.createdAt = now;
        }
        this.updatedAt = now;
    }

    public void touchForUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }
}
