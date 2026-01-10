package com.retail.inventory.order_service.api.dto.inventory;

import com.retail.inventory.order_service.domain.model.document.inventory.CategorySnapshot;

public record CategorySnapshotDto(
        String name,
        String description
) {
    public static CategorySnapshot toEntity(CategorySnapshotDto snapshot, Long version) {
        return new CategorySnapshot(
                snapshot.name(),
                snapshot.description(),
                version
        );
    }
}
