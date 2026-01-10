package com.retail.inventory.order_service.infrastructure.model.fulfillment;

public record OrderFulfilledEvent(
        String orderId,
        String fulfillmentSnapshotId
) {
}
