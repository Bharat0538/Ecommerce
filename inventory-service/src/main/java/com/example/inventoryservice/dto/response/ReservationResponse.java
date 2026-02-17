package com.example.inventoryservice.dto.response;

import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
public class ReservationResponse {
    private String reservationId;
    private List<ReservationItemResponse> items;
    private OffsetDateTime expiresAt;
}
