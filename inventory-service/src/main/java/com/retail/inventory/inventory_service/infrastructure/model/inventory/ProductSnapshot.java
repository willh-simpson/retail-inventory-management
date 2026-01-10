package com.retail.inventory.inventory_service.infrastructure.model.inventory;

import com.retail.inventory.inventory_service.domain.model.inventory.Product;

import java.util.Map;

public record ProductSnapshot(
        String sku,
        String name,
        String description,
        double price,
        Map<String, Object> attributes
) {
    public static ProductSnapshot fromEntity(Product product) {
        return new ProductSnapshot(
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                Map.of(
                        "category", product.getCategory().getName()
                )
        );
    }
}
