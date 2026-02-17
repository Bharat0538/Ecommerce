package com.example.inventoryservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReleaseStockRequest {
    @NotBlank
    private String reservationId;

    private String reason;
}
