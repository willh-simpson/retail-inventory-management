package com.retail.inventory.catalog_service.infrastructure.model.inventory;

public record InventoryAvailabilityUpdatedEvent(
        String productSku,
        int availableQuantity,
        int reservedQuantity
) {
}
