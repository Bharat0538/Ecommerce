package com.example.inventoryservice.repository;

import com.example.inventoryservice.model.ProcessedOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;

@Repository
public interface ProcessedOrderRepository extends JpaRepository<ProcessedOrder, String> {
    void deleteByProcessedAtBefore(OffsetDateTime processedAt);
}
