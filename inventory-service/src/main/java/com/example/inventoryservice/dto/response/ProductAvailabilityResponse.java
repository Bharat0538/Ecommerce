package com.example.inventoryservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ProductAvailabilityResponse {
    private String productId;
    private String sku;
    private boolean available;
    private int availableQuantity;
    private int requestedQuantity;
}
