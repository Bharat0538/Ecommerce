package com.example.inventoryservice.tasks;

import com.example.inventoryservice.service.InventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationCleanupTask {

    private static final Logger log = LoggerFactory.getLogger(ReservationCleanupTask.class);

    @Autowired
    private InventoryService inventoryService;

    // Run every 5 minutes
    @Scheduled(fixedRate = 300000)
    public void expireReservations() {
        log.info("expireReservations - Starting task.");
        int releasedCount = inventoryService.releaseExpiredReservations();
        log.info("expireReservations - Task finished. Released {} reservations.", releasedCount);
    }
}
