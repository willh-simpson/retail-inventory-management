package com.retail.inventory.catalog_service.infrastructure.model.inventory;

import java.util.Map;

public record ProductSnapshot(
        String sku,
        String name,
        String description,
        double price,
        Map<String, Object> attributes
) {
}
