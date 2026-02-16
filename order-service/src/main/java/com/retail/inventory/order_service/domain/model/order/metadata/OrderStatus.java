package com.retail.inventory.order_service.domain.model.order.metadata;

public enum OrderStatus {
    PENDING_RETRY,
    CONFIRMED,
    FULFILLMENT_STARTED,
    FULFILLMENT_PROCESSED,
    COMPLETED,
    FULFILLMENT_FAILED,
    CANCELLED
}
