package com.retail.inventory.inventory_service.api.dto.inventory.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record InventoryRequest(
        Long id,
        @JsonProperty("product_id") Long productId,
        int quantity,
        String location,
        @JsonProperty("last_updated") Instant lastUpdated
) {
}
