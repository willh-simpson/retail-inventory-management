package com.retail.inventory.inventory_service.infrastructure.model.fulfillment;

import java.util.List;

public record OrderFulfilledEvent(
        Long orderId,
        List<OrderFulfilledItem> items
) {
    public record OrderFulfilledItem(
            String sku,
            int quantity
    ) { }
}
