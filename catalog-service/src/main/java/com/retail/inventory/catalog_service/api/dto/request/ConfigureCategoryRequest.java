package com.retail.inventory.catalog_service.api.dto.request;

public record ConfigureCategoryRequest(
        String name,
        String description,
        String parentId
) {
}
