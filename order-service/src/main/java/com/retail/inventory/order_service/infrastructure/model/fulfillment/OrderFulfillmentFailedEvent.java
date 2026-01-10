package com.retail.inventory.order_service.infrastructure.model.fulfillment;

public record OrderFulfillmentFailedEvent(
        String orderId,
        String failureReason
) {
}
