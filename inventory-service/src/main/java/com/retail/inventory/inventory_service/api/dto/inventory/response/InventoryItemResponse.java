package com.retail.inventory.inventory_service.api.dto.inventory.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record InventoryItemResponse(
        Long id,
        @JsonProperty("product_id") Long productId,
        int quantity,
        String location,
        @JsonProperty("last_updated") Instant lastUpdated) {
    public static InventoryItemResponse fromEntity(InventoryItem item) {
        return new InventoryItemResponse(item.getId(), item.getProduct().getId(), item.getQuantity(), item.getLocation(), item.getLastUpdated());
    }

    public static List<InventoryItemResponse> fromEntityList(List<InventoryItem> items) {
        List<InventoryItemResponse> dtoList = new ArrayList<>();

        for (InventoryItem item : items) {
            dtoList.add(fromEntity(item));
        }

        return dtoList;
    }
}

