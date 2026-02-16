package com.retail.inventory.warehouse_service.domain.repository.inventory;

import com.retail.inventory.warehouse_service.domain.model.inventory.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<InventoryItem, Long> {
    Optional<InventoryItem> findBySku(String sku);
    List<InventoryItem> findBySectionId(Long sectionId);

    boolean existsBySku(String sku);
}
