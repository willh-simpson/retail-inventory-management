package com.retail.inventory.order_service.infrastructure.model.fulfillment;

public record StockCommitmentFailedEvent(
        Long orderId,
        String reason
) {
    public static final String INSUFFICIENT_INVENTORY = "INSUFFICIENT_INVENTORY";
    public static final String ITEMS_NOT_FOUND = "ITEMS_NOT_FOUND";
    public static final String INSUFFICIENT_AND_NOT_FOUND = "INSUFFICIENT_INVENTORY_AND_ITEMS_NOT_FOUND";
}
