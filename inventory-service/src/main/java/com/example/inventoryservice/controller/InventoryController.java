package com.example.inventoryservice.controller;

import com.example.inventoryservice.dto.request.AvailabilityCheckRequest;
import com.example.inventoryservice.dto.request.ReleaseStockRequest;
import com.example.inventoryservice.dto.request.ReserveStockRequest;
import com.example.inventoryservice.dto.request.UpsertInventoryRequest;
import com.example.inventoryservice.dto.response.InventoryResponse;
import com.example.inventoryservice.dto.response.ProductAvailabilityResponse;
import com.example.inventoryservice.dto.response.ReservationResponse;
import com.example.inventoryservice.service.InventoryService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private static final Logger log = LoggerFactory.getLogger(InventoryController.class);

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/products/{productId}")
    public InventoryResponse getInventory(@PathVariable String productId) {
        log.info("InventoryController::getInventory productId={}", productId);
        return inventoryService.getInventory(productId);
    }

    @PostMapping("/check-availability")
    public List<ProductAvailabilityResponse> checkAvailability(@Valid @RequestBody AvailabilityCheckRequest request) {
        log.info("InventoryController::checkAvailability items={}", request.getItems().size());
        return inventoryService.checkAvailability(request);
    }

    @PostMapping("/reserve")
    public ReservationResponse reserveStock(@Valid @RequestBody ReserveStockRequest request) {
        log.info("InventoryController::reserveStock userId={} orderId={} items={}", request.getUserId(), request.getOrderId(), request.getItems().size());
        return inventoryService.reserveStock(request);
    }

    @PostMapping("/release")
    public ResponseEntity<Void> releaseStock(@Valid @RequestBody ReleaseStockRequest request) {
        log.info("InventoryController::releaseStock reservationId={}", request.getReservationId());
        inventoryService.releaseStock(request.getReservationId(), request.getReason());
        return ResponseEntity.noContent().build();
    }

    // Internal setup endpoint to seed stock quickly for local integration tests.
    @PostMapping("/admin/upsert")
    public InventoryResponse upsertInventory(@Valid @RequestBody UpsertInventoryRequest request) {
        log.info("InventoryController::upsertInventory productId={}", request.getProductId());
        return inventoryService.upsertInventory(request);
    }
}
