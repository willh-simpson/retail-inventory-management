package com.retail.inventory.warehouse_service.api.dto.response.manifest;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.retail.inventory.warehouse_service.domain.model.manifest.OrderManifest;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record OrderManifestResponse(
        @JsonProperty("store_id") String storeId,
        @JsonProperty("order_date") LocalDate orderDate,
        List<Section> sections,
        @JsonProperty("created_at") Instant createdAt
) {
    public record Section(
            @JsonProperty("section_code") String sectionCode,
            List<LineItem> items
    ) { }

    public record LineItem(
            String sku,
            @JsonProperty("requested_quantity") int requestedQuantity
    ) { }

    public static OrderManifestResponse fromEntity(OrderManifest manifest) {
        return new OrderManifestResponse(
                manifest.getStoreId(),
                manifest.getOrderDate(),
                manifest.getSections()
                        .stream()
                        .map(section ->
                                new Section(
                                        section.getSectionCode(),
                                        section.getItems()
                                                .stream()
                                                .map(item ->
                                                        new LineItem(
                                                                item.getSku(),
                                                                item.getRequestedQuantity()
                                                        )
                                                )
                                                .toList()
                                )
                        )
                        .toList(),
                manifest.getCreatedAt()
        );
    }
}
