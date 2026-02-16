package com.retail.inventory.warehouse_service.api.dto.response.fulfillment;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.retail.inventory.warehouse_service.domain.model.fulfillment.WarehouseFulfillmentSnapshot;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record WarehouseFulfillmentSnapshotResponse(
        @JsonProperty("store_id") String storeId,
        @JsonProperty("order_date") LocalDate orderDate,
        List<Section> sections,
        WarehouseFulfillmentSnapshot.Status status,
        @JsonProperty("created_at") Instant createdAt
) {
    public record Section(
            @JsonProperty("section_code") String sectionCode,
            List<LineItem> items,
            @JsonProperty("item_metadata") List<ItemMetadata> itemMetadata
    ) { }

    public record LineItem(
            String sku,
            @JsonProperty("requested_quantity") int requestedQuantity,
            @JsonProperty("fulfilled_quantity") int fulfilledQuantity
    ) { }

    public record ItemMetadata(
            String sku,
            WarehouseFulfillmentSnapshot.ItemMetadata.ItemStatus status,
            String message
    ) { }

    public static WarehouseFulfillmentSnapshotResponse fromSnapshot(WarehouseFulfillmentSnapshot snapshot) {
        return new WarehouseFulfillmentSnapshotResponse(
                snapshot.getStoreId(),
                snapshot.getOrderDate(),
                snapshot.getSections()
                        .stream()
                        .map(section ->
                                new WarehouseFulfillmentSnapshotResponse.Section(
                                        section.getSectionCode(),
                                        section.getItems()
                                                .stream()
                                                .map(item ->
                                                        new LineItem(
                                                                item.getSku(),
                                                                item.getRequestedQuantity(),
                                                                item.getRequestedQuantity()
                                                        )
                                                )
                                                .toList(),
                                        section.getItemMetadata()
                                                .stream()
                                                .map(metadata ->
                                                        new ItemMetadata(
                                                                metadata.getSku(),
                                                                metadata.getStatus(),
                                                                metadata.getMessage()
                                                        )
                                                )
                                                .toList()
                                )
                        )
                        .toList(),
                snapshot.getStatus(),
                snapshot.getCreatedAt()
        );
    }
}
