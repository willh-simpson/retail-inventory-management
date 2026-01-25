package com.retail.inventory.inventory_service.infrastructure.model.inventory;

import com.retail.inventory.inventory_service.domain.model.inventory.Category;

public record CategorySnapshot(
        String name,
        String description
) {
    public static CategorySnapshot fromEntity(Category category) {
        return new CategorySnapshot(category.getName(), category.getDescription());
    }
}
