package com.retail.inventory.inventory_service.infrastructure.model.inventory;

import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;

import java.time.Instant;

public record InventorySnapshot(
        Long productId,
        String productSku,
        int quantity,
        String location,
        Instant lastUpdated
) {
    public static InventorySnapshot fromEntity(InventoryItem item) {
        return new InventorySnapshot(
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getQuantity(),
                item.getLocation(),
                item.getLastUpdated()
        );
    }
}
