package com.example.inventoryservice.dto.response;

import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class InventoryResponse {
    private String productId;
    private String sku;
    private int totalStock;
    private int availableStock;
    private int reservedStock;
    private int soldStock;
    private String warehouseId;
    private OffsetDateTime lastRestockedAt;
    private OffsetDateTime updatedAt;
}
