package com.example.inventoryservice.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class ReserveStockRequest {
    @Valid
    @NotEmpty
    private List<ReserveStockItemRequest> items;

    @NotBlank
    private String userId;

    private String orderId;

    @Min(1)
    private Integer expiresInMinutes = 10;
}
