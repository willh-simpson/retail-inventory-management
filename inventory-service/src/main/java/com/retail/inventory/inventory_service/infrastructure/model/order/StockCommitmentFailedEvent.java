package com.retail.inventory.inventory_service.infrastructure.model.order;

public record StockCommitmentFailedEvent(
        Long orderId,
        String failureReason
) {
    public static final String INSUFFICIENT_INVENTORY = "INSUFFICIENT_INVENTORY";
    public static final String ITEMS_NOT_FOUND = "ITEMS_NOT_FOUND";
    public static final String INSUFFICIENT_AND_NOT_FOUND = "INSUFFICIENT_INVENTORY_AND_ITEMS_NOT_FOUND";
}
