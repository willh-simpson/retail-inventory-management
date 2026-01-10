package com.retail.inventory.inventory_service.infrastructure.model.order;

import java.util.List;

public record InventoryReservationEvent(
        Long orderId,
        List<ReservationLineItem> items
) {
    public record ReservationLineItem(
            String sku,
            int quantity
    ) { }
}
