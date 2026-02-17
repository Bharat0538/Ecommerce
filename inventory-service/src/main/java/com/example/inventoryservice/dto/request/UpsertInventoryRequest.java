package com.example.inventoryservice.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpsertInventoryRequest {
    @NotBlank
    private String productId;

    @NotBlank
    private String sku;

    @NotBlank
    private String warehouseId;

    @Min(0)
    private int totalStock;

    @Min(0)
    private int availableStock;

    @Min(0)
    private int soldStock;
}
