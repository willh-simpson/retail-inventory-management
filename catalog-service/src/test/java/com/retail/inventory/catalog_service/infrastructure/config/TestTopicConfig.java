package com.retail.inventory.catalog_service.infrastructure.config;

import lombok.AllArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@AllArgsConstructor
@TestConfiguration
@EnableConfigurationProperties(TestTopicsProperties.class)
public class TestTopicConfig {
    private final TestTopicsProperties topics;

    @Bean
    public NewTopic inventorySnapshotsTest() {
        return TopicBuilder
                .name(topics.inventorySnapshots())
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic productSnapshotsTest() {
        return TopicBuilder
                .name(topics.productSnapshots())
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic inventoryAvailabilityUpdatedTest() {
        return TopicBuilder
                .name(topics.inventoryAvailabilityUpdated())
                .partitions(1)
                .replicas(1)
                .build();
    }
}
