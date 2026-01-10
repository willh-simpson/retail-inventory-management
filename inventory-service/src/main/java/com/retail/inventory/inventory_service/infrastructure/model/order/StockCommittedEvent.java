package com.retail.inventory.inventory_service.infrastructure.model.order;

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
