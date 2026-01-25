package com.retail.inventory.order_service.infrastructure.event.model;

public enum OutboxStatus {
    PENDING,
    PUBLISHED,
    FAILED
}
