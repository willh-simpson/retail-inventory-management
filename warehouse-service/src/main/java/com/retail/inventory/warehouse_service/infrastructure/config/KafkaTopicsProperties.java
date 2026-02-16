package com.retail.inventory.warehouse_service.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "spring.kafka.topics")
public record KafkaTopicsProperties(
        String warehouseFulfillmentCompleted,
        String orderManifestSubmitted
) {
}
