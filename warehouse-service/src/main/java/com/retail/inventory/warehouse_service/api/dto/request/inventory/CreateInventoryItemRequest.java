package com.retail.inventory.warehouse_service.api.dto.request.inventory;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateInventoryItemRequest(
        String sku,
        String name,
        @JsonProperty("section_id") Long sectionId,
        int quantity
) {
}
