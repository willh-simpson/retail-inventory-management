package com.retail.inventory.order_service.infrastructure.model.fulfillment;

import java.util.List;

public record StockCommittedEvent(
        Long orderId,
        List<CommitLineItem> committedItems
) {
    public record CommitLineItem(
            String sku,
            int quantity
    ) { }
}
