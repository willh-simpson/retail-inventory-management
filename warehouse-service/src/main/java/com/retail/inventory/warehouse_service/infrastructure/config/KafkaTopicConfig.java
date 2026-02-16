package com.retail.inventory.warehouse_service.infrastructure.config;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@RequiredArgsConstructor
@Configuration
public class KafkaTopicConfig {
    private final KafkaTopicsProperties topics;

    @Bean
    public NewTopic warehouseFulfillmentCompleted() {
        return TopicBuilder
                .name(topics.warehouseFulfillmentCompleted())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic orderManifestSubmitted() {
        return TopicBuilder
                .name(topics.orderManifestSubmitted())
                .partitions(3)
                .replicas(1)
                .build();
    }
}
