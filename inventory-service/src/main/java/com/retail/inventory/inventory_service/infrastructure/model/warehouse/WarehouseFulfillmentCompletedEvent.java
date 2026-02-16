package com.retail.inventory.inventory_service.infrastructure.model.warehouse;

import java.time.LocalDate;
import java.util.List;

public record WarehouseFulfillmentCompletedEvent(
        String fulfillmentManifestId,
        String storeId,
        LocalDate orderDate,
        List<Section> sections
) {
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
