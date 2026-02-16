package com.retail.inventory.inventory_service.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "spring.kafka.topics")
public record TestTopicsProperties(
        String categorySnapshots,
        String inventorySnapshots,
        String productSnapshots,

        String orderCreated,
        String orderFulfilled,
        String orderFulfillmentFailed,

        String reservedInventory,
        String reservationReleased,
        String inventoryAvailabilityUpdated,

        String stockCommitted,
        String stockCommitmentFailed,

        String warehouseFulfillmentCompleted,

        String outboxEvent
) {
}
