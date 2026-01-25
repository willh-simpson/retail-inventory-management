package com.retail.inventory.catalog_service.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.retail.inventory.catalog_service.domain.model.catalog.CatalogItem;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.ItemStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record CatalogItemResponse(
        String id,
        @JsonProperty("product_sku") String productSku,
        String name,
        String description,
        String location,
        double price,
        @JsonProperty("available_quantity") int availableQuantity,
        @JsonProperty("reserved_quantity") int reservedQuantity,
        @JsonProperty("last_updated") Instant lastUpdated,
        @JsonProperty("category_id") String categoryId,
        @JsonProperty("category_path") List<String> categoryPath,
        @JsonProperty("item_status") ItemStatus status
) {
    public static CatalogItemResponse fromEntity(CatalogItem item) {
        return new CatalogItemResponse(
                item.getId(),
                item.getProductSku(),
                item.getName(),
                item.getDescription(),
                item.getLocation(),
                item.getPrice(),
                item.getAvailableQuantity(),
                item.getReservedQuantity(),
                item.getLastUpdated(),
                item.getCategoryId(),
                item.getCategoryPath(),
                item.getStatus()
        );
    }

    public static List<CatalogItemResponse> fromEntityList(List<CatalogItem> items) {
        List<CatalogItemResponse> responseItems = new ArrayList<>();

        for (CatalogItem item : items) {
            responseItems.add(fromEntity(item));
        }

        return responseItems;
    }
}
