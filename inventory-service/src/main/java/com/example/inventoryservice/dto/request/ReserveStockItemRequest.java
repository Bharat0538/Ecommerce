package com.example.inventoryservice.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReserveStockItemRequest {
    @NotBlank
    private String productId;

    @Min(1)
    private int quantity;
}
