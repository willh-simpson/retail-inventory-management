package com.retail.inventory.order_service.api.dto.inventory;

import com.retail.inventory.order_service.domain.model.document.inventory.InventorySnapshot;

import java.time.Instant;

public record InventorySnapshotDto(
        String productSku,
        int quantity,
        String location,
        Instant lastUpdated
) {
    public static InventorySnapshot toEntity(InventorySnapshotDto snapshot, Long version) {
        return new InventorySnapshot(
                snapshot.productSku(),
                snapshot.quantity(),
                snapshot.location(),
                snapshot.lastUpdated(),
                version
        );
    }
}
