package com.retail.inventory.inventory_service.infrastructure.model.inventory;

public record InventoryAvailabilityUpdatedEvent(
        String productSku,
        int availableQuantity,
        int reservedQuantity
) {
}
