package com.retail.inventory.catalog_service.infrastructure.model.inventory;

import java.time.Instant;

public record InventorySnapshot(
        String productSku,
        int availableQuantity,
        int reservedQuantity,
        String location,
        Instant lastUpdated
) {
}
