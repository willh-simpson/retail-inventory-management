package com.retail.inventory.catalog_service.api.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CatalogItemRequest(
        @JsonProperty("product_sku") String productSku,
        String name,
        String description,
        String location,
        double price,
        @JsonProperty("available_quantity") int availableQuantity,
        @JsonProperty("reserved_quantity") int reservedQuantity,
        @JsonProperty("category_id") String categoryId
) {
}
