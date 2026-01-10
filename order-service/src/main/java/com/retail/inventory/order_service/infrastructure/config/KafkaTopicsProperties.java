package com.retail.inventory.order_service.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "spring.kafka.topics")
public record KafkaTopicsProperties(
        String orderFulfilled,
        String orderFulfillmentFailed,
        String orderCreated,
        String outboxEvent
) {
}
