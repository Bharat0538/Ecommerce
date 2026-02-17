package com.example.inventoryservice.tasks;

import com.example.inventoryservice.repository.ProcessedOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Component
public class ProcessedOrderCleanupTask {

    private static final Logger log = LoggerFactory.getLogger(ProcessedOrderCleanupTask.class);
    private static final int RETENTION_DAYS = 30;

    private final ProcessedOrderRepository processedOrderRepository;

    public ProcessedOrderCleanupTask(ProcessedOrderRepository processedOrderRepository) {
        this.processedOrderRepository = processedOrderRepository;
    }

    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void cleanupProcessedOrders() {
        log.info("cleanupProcessedOrders - Starting task.");
        OffsetDateTime retentionDate = OffsetDateTime.now().minusDays(RETENTION_DAYS);
        processedOrderRepository.deleteByProcessedAtBefore(retentionDate);
        log.info("cleanupProcessedOrders - Task finished. Removed entries older than {}.", retentionDate);
    }
}
