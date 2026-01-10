package com.retail.inventory.inventory_service.api.dto.inventory.request;

public record CategoryRequest(
        Long id,
        String name,
        String description
) {
}
