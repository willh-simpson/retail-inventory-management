package com.retail.inventory.catalog_service.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "spring.kafka.topics")
public record TestTopicsProperties(
        String inventorySnapshots,
        String productSnapshots,

        String inventoryAvailabilityUpdated
) {
}
