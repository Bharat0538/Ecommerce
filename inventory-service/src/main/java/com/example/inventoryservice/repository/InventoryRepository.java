package com.example.inventoryservice.repository;

import com.example.inventoryservice.model.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, String> {

    @Modifying
    @Query("UPDATE Inventory i " +
           "SET i.availableStock = i.availableStock - :quantity, " +
           "i.reservedStock = i.reservedStock + :quantity, " +
           "i.updatedAt = CURRENT_TIMESTAMP " +
           "WHERE i.productId = :productId AND i.availableStock >= :quantity")
    int reserveStock(@Param("productId") String productId, @Param("quantity") int quantity);

    @Modifying
    @Query("UPDATE Inventory i " +
           "SET i.availableStock = i.availableStock + :quantity, " +
           "i.reservedStock = i.reservedStock - :quantity, " +
           "i.updatedAt = CURRENT_TIMESTAMP " +
           "WHERE i.productId = :productId AND i.reservedStock >= :quantity")
    int releaseStock(@Param("productId") String productId, @Param("quantity") int quantity);
}
