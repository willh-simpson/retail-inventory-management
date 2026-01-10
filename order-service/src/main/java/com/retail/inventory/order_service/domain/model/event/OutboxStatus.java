package com.retail.inventory.order_service.domain.model.event;

public enum OutboxStatus {
    PENDING,
    PUBLISHED,
    FAILED
}
