package com.example.inventoryservice.service;

import com.example.inventoryservice.dto.request.AvailabilityCheckRequest;
import com.example.inventoryservice.dto.request.ReserveStockRequest;
import com.example.inventoryservice.dto.request.UpsertInventoryRequest;
import com.example.inventoryservice.dto.response.InventoryResponse;
import com.example.inventoryservice.dto.response.ProductAvailabilityResponse;
import com.example.inventoryservice.dto.response.ReservationItemResponse;
import com.example.inventoryservice.dto.response.ReservationResponse;
import com.example.inventoryservice.exception.InsufficientStockException;
import com.example.inventoryservice.exception.InventoryNotFoundException;
import com.example.inventoryservice.model.Inventory;
import com.example.inventoryservice.model.InventoryReservation;
import com.example.inventoryservice.model.ReservationStatus;
import com.example.inventoryservice.repository.InventoryRepository;
import com.example.inventoryservice.repository.InventoryReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryRepository inventoryRepository;
    private final InventoryReservationRepository reservationRepository;

    public InventoryService(InventoryRepository inventoryRepository,
                            InventoryReservationRepository reservationRepository) {
        this.inventoryRepository = inventoryRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional(readOnly = true)
    public InventoryResponse getInventory(String productId) {
        log.info("InventoryService::getInventory productId={}", productId);
        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() -> new InventoryNotFoundException(productId));
        return toInventoryResponse(inventory);
    }

    @Transactional(readOnly = true)
    public List<ProductAvailabilityResponse> checkAvailability(AvailabilityCheckRequest request) {
        log.info("InventoryService::checkAvailability items={}", request.getItems().size());
        List<ProductAvailabilityResponse> responses = new ArrayList<>();

        for (var item : request.getItems()) {
            Inventory inventory = inventoryRepository.findById(item.getProductId()).orElse(null);
            int availableQty = inventory == null ? 0 : inventory.getAvailableStock();
            String sku = inventory == null ? null : inventory.getSku();
            boolean available = availableQty >= item.getQuantity();
            responses.add(new ProductAvailabilityResponse(item.getProductId(), sku, available, availableQty, item.getQuantity()));
        }

        return responses;
    }

    @Transactional
    public ReservationResponse reserveStock(ReserveStockRequest request) {
        log.info("InventoryService::reserveStock userId={} orderId={} items={} expiresInMinutes={}",
                request.getUserId(), request.getOrderId(), request.getItems().size(), request.getExpiresInMinutes());

        String reservationId = "res-" + UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime expiresAt = now.plusMinutes(request.getExpiresInMinutes() == null ? 10 : request.getExpiresInMinutes());

        List<ReservationItemResponse> itemResponses = new ArrayList<>();

        for (var item : request.getItems()) {
            int updatedRows = inventoryRepository.reserveStock(item.getProductId(), item.getQuantity());
            if (updatedRows == 0) {
                throw new InsufficientStockException("Insufficient stock for productId=" + item.getProductId());
            }

            InventoryReservation reservation = new InventoryReservation();
            reservation.setId(UUID.randomUUID());
            reservation.setReservationId(reservationId);
            reservation.setOrderId(request.getOrderId());
            reservation.setUserId(request.getUserId());
            reservation.setProductId(item.getProductId());
            reservation.setQuantity(item.getQuantity());
            reservation.setStatus(ReservationStatus.RESERVED);
            reservation.setCreatedAt(now);
            reservation.setExpiresAt(expiresAt);
            reservationRepository.save(reservation);

            itemResponses.add(new ReservationItemResponse(item.getProductId(), item.getQuantity(), "RESERVED"));
        }

        ReservationResponse response = new ReservationResponse();
        response.setReservationId(reservationId);
        response.setItems(itemResponses);
        response.setExpiresAt(expiresAt);

        log.info("InventoryService::reserveStock completed reservationId={} items={}", reservationId, itemResponses.size());
        return response;
    }

    @Transactional
    public void releaseStock(String reservationId, String reason) {
        log.info("InventoryService::releaseStock reservationId={} reason={}", reservationId, reason);

        List<InventoryReservation> reservations = reservationRepository.findAllByReservationId(reservationId);
        if (reservations.isEmpty()) {
            log.info("InventoryService::releaseStock no reservations found for reservationId={}", reservationId);
            return;
        }

        for (InventoryReservation reservation : reservations) {
            if (reservation.getStatus() != ReservationStatus.RESERVED) {
                continue;
            }

            inventoryRepository.releaseStock(reservation.getProductId(), reservation.getQuantity());
            reservation.setStatus(ReservationStatus.CANCELLED);
            reservationRepository.save(reservation);
        }
    }

    @Transactional
    public int releaseExpiredReservations() {
        List<InventoryReservation> expired = reservationRepository.findAllExpiredReservations(ReservationStatus.RESERVED, OffsetDateTime.now());
        if (expired.isEmpty()) {
            return 0;
        }

        for (InventoryReservation reservation : expired) {
            inventoryRepository.releaseStock(reservation.getProductId(), reservation.getQuantity());
            reservation.setStatus(ReservationStatus.CANCELLED);
            reservationRepository.save(reservation);
        }
        return expired.size();
    }

    @Transactional
    public int releaseByOrderId(String orderId, String reason) {
        log.info("InventoryService::releaseByOrderId orderId={} reason={}", orderId, reason);
        List<InventoryReservation> reservations = reservationRepository.findAllByOrderId(orderId);
        if (reservations.isEmpty()) {
            return 0;
        }

        int released = 0;
        for (InventoryReservation reservation : reservations) {
            if (reservation.getStatus() != ReservationStatus.RESERVED) {
                continue;
            }

            inventoryRepository.releaseStock(reservation.getProductId(), reservation.getQuantity());
            reservation.setStatus(ReservationStatus.CANCELLED);
            reservationRepository.save(reservation);
            released++;
        }

        log.info("InventoryService::releaseByOrderId completed orderId={} released={}", orderId, released);
        return released;
    }

    @Transactional
    public InventoryResponse upsertInventory(UpsertInventoryRequest request) {
        log.info("InventoryService::upsertInventory productId={} sku={} warehouseId={} total={} available={} sold={}",
                request.getProductId(), request.getSku(), request.getWarehouseId(),
                request.getTotalStock(), request.getAvailableStock(), request.getSoldStock());

        Inventory inventory = inventoryRepository.findById(request.getProductId()).orElseGet(Inventory::new);
        inventory.setProductId(request.getProductId());
        inventory.setSku(request.getSku());
        inventory.setWarehouseId(request.getWarehouseId());
        inventory.setTotalStock(request.getTotalStock());
        inventory.setAvailableStock(request.getAvailableStock());
        inventory.setSoldStock(request.getSoldStock());
        inventory.setReservedStock(Math.max(0, request.getTotalStock() - request.getAvailableStock() - request.getSoldStock()));

        OffsetDateTime now = OffsetDateTime.now();
        inventory.setLastRestockedAt(now);
        inventory.setUpdatedAt(now);

        return toInventoryResponse(inventoryRepository.save(inventory));
    }

    private InventoryResponse toInventoryResponse(Inventory inventory) {
        InventoryResponse response = new InventoryResponse();
        response.setProductId(inventory.getProductId());
        response.setSku(inventory.getSku());
        response.setTotalStock(inventory.getTotalStock());
        response.setAvailableStock(inventory.getAvailableStock());
        response.setReservedStock(inventory.getReservedStock());
        response.setSoldStock(inventory.getSoldStock());
        response.setWarehouseId(inventory.getWarehouseId());
        response.setLastRestockedAt(inventory.getLastRestockedAt());
        response.setUpdatedAt(inventory.getUpdatedAt());
        return response;
    }
}
