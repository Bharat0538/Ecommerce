package com.example.inventoryservice.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class AvailabilityCheckRequest {
    @Valid
    @NotEmpty
    private List<AvailabilityItemRequest> items;
}
