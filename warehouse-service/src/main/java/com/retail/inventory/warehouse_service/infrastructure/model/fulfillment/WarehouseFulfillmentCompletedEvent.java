package com.retail.inventory.warehouse_service.infrastructure.model.fulfillment;

import com.retail.inventory.warehouse_service.domain.model.fulfillment.WarehouseFulfillmentSnapshot;

import java.time.LocalDate;
import java.util.List;

public record WarehouseFulfillmentCompletedEvent(
        String fulfillmentManifestId,
        String storeId,
        LocalDate orderDate,
        List<Section> sections
) {
    public static WarehouseFulfillmentCompletedEvent fromSnapshot(WarehouseFulfillmentSnapshot snapshot) {
        return new WarehouseFulfillmentCompletedEvent(
                snapshot.getId(),
                snapshot.getStoreId(),
                snapshot.getOrderDate(),
                snapshot.getSections()
                        .stream()
                        .map(section ->
                                new Section(
                                        section.getSectionCode(),
                                        section.getItems()
                                                .stream()
                                                .map(item ->
                                                        new LineItem(
                                                                item.getSku(),
                                                                item.getRequestedQuantity(),
                                                                item.getFulfilledQuantity()
                                                        )
                                                )
                                                .toList()
                                )
                        )
                        .toList()
        );
    }

    public record Section(
            String sectionCode,
            List<LineItem> items
    ) { }

    public record LineItem(
            String sku,
            int requestedQuantity,
            int fulfilledQuantity
    ) { }
}
