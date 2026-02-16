package com.retail.inventory.common.messaging.model;

public enum EventType {
    // product events
    PRODUCT_CREATED,
    PRODUCT_UPDATED,

    // inventory events
    INVENTORY_CREATED,
    INVENTORY_UPDATED,
    INVENTORY_RESERVED,
    INVENTORY_RESERVATION_RELEASED,
    INVENTORY_COMMITTED,
    INVENTORY_COMMITMENT_FAILED,

    // category events
    CATEGORY_CREATED,
    CATEGORY_UPDATED,

    // order events
    ORDER_CREATED,
    ORDER_UPDATED,
    ORDER_CANCELLED,

    // fulfillment events
    ORDER_FULFILLMENT_STARTED,
    ORDER_FULFILLED,
    ORDER_FULFILLMENT_FAILED,

    // warehouse events
    WAREHOUSE_FULFILLMENT_COMPLETED,
    WAREHOUSE_ORDER_MANIFEST_SUBMITTED
}
