package com.example.inventoryservice.model;

import io.hypersistence.utils.hibernate.type.json.JsonType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Type;

import java.time.OffsetDateTime;
import java.util.Map;

@Entity
@Getter
@Setter
@Table(name = "inventory_items")
public class Inventory {

    @Id
    private String productId;

    private String sku;
    private String warehouseId;
    private int totalStock;
    private int availableStock;
    private int reservedStock;
    private int soldStock;
    private OffsetDateTime lastRestockedAt;
    private OffsetDateTime updatedAt;

    @Type(JsonType.class)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @Version
    private Long version;
}
