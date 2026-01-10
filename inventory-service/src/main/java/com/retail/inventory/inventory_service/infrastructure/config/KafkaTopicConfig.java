package com.retail.inventory.inventory_service.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {
    private final KafkaTopicsProperties topics;

    public KafkaTopicConfig(KafkaTopicsProperties topics) {
        this.topics = topics;
    }

    @Bean
    public NewTopic categorySnapshots() {
        return TopicBuilder
                .name(topics.categorySnapshots())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic inventorySnapshots() {
        return TopicBuilder
                .name(topics.inventorySnapshots())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic productSnapshots() {
        return TopicBuilder
                .name(topics.productSnapshots())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic inventoryReserved() {
        return TopicBuilder
                .name(topics.inventoryReserved())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic reservationReleased() {
        return TopicBuilder
                .name(topics.reservationReleased())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic stockCommitted() {
        return TopicBuilder
                .name(topics.stockCommitted())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic stockCommitmentFailed() {
        return TopicBuilder
                .name(topics.stockCommitmentFailed())
                .partitions(3)
                .replicas(1)
                .build();
    }
}
