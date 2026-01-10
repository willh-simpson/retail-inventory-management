package com.retail.inventory.inventory_service.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "spring.kafka.topics")
public record KafkaTopicsProperties(
        String categorySnapshots,
        String inventorySnapshots,
        String productSnapshots,
        String inventoryReserved,
        String reservationReleased,
        String stockCommitted,
        String stockCommitmentFailed
) {
}
