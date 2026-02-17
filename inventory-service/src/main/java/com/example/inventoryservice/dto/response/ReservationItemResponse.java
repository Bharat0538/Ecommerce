package com.example.inventoryservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ReservationItemResponse {
    private String productId;
    private int quantity;
    private String status;
}
