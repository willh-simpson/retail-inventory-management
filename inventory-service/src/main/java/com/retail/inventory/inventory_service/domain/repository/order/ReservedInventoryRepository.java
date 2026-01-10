package com.retail.inventory.inventory_service.domain.repository.order;

import com.retail.inventory.inventory_service.domain.model.order.ReservedInventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReservedInventoryRepository extends JpaRepository<ReservedInventory, Long> {
    List<ReservedInventory> findByOrderId(Long orderId);
    boolean existsByOrderId(Long orderId);
    @Query("""
        SELECT COALESCE(SUM(r.quantity), 0)
        FROM ReservedInventory r
        WHERE r.sku = :sku
            AND r.status = 'RESERVED'
    """)
    int sumActiveReservationsForSku(@Param("sku") String sku);
}
