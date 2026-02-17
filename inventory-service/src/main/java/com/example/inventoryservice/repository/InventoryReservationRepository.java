package com.example.inventoryservice.repository;

import com.example.inventoryservice.model.InventoryReservation;
import com.example.inventoryservice.model.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, UUID> {

    List<InventoryReservation> findAllByReservationId(String reservationId);

    List<InventoryReservation> findAllByOrderId(String orderId);

    @Query("SELECT r FROM InventoryReservation r WHERE r.status = :status AND r.expiresAt < :now")
    List<InventoryReservation> findAllExpiredReservations(ReservationStatus status, OffsetDateTime now);
}
