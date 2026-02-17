package com.example.inventoryservice.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "stock_reservations")
public class InventoryReservation {

    @Id
    private UUID id;

    private String reservationId;
    private String orderId;
    private String userId;
    private String productId;
    private int quantity;

    @Enumerated(EnumType.STRING)
    private ReservationStatus status;

    private OffsetDateTime createdAt;
    private OffsetDateTime expiresAt;
}
