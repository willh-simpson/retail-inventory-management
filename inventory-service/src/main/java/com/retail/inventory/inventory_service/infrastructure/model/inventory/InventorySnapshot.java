package com.retail.inventory.inventory_service.infrastructure.model.inventory;

import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;

import java.time.Instant;

public record InventorySnapshot(
        Long productId,
        String productSku,
        int quantity,
        int availableQuantity,
        int reservedQuantity,
        String location,
        Instant lastUpdated
) {
    public static InventorySnapshot fromEntity(InventoryItem item, int availableQuantity) {
        return new InventorySnapshot(
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getQuantity(),
                availableQuantity,
                getReservedQuantity(item.getQuantity(), availableQuantity),
                item.getLocation(),
                item.getLastUpdated()
        );
    }

    public static int getReservedQuantity(int quantity, int availableQuantity) {
        return quantity - availableQuantity;
    }
}
