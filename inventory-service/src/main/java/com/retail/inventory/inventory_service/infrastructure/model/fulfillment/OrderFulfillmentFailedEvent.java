package com.retail.inventory.inventory_service.infrastructure.model.fulfillment;

import java.util.List;

public record OrderFulfillmentFailedEvent(
        Long orderId,
        List<OrderFulfillmentFailedItem> items
) {
    public record OrderFulfillmentFailedItem(
            String sku,
            int quantity
    ) { }
}
