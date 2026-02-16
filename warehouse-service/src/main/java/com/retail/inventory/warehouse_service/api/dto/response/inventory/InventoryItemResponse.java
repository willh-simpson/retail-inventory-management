package com.retail.inventory.warehouse_service.api.dto.response.inventory;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.retail.inventory.warehouse_service.domain.model.inventory.InventoryItem;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record InventoryItemResponse(
        String sku,
        String name,
        @JsonProperty("section_id") Long sectionId,
        int quantity,
        @JsonProperty("last_updated") Instant lastUpdated
) {
    public static InventoryItemResponse fromEntity(InventoryItem item) {
        return new InventoryItemResponse(
                item.getSku(),
                item.getName(),
                item.getSectionId(),
                item.getQuantity(),
                item.getLastUpdated()
        );
    }

    public static List<InventoryItemResponse> fromEntityList(List<InventoryItem> items) {
        List<InventoryItemResponse> dtoList = new ArrayList<>();

        for (InventoryItem item : items) {
            dtoList.add(
                    new InventoryItemResponse(
                            item.getSku(),
                            item.getName(),
                            item.getSectionId(),
                            item.getQuantity(),
                            item.getLastUpdated()
                    )
            );
        }

        return dtoList;
    }
}
