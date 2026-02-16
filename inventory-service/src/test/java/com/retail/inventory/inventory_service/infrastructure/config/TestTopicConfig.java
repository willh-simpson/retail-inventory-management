package com.retail.inventory.inventory_service.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@TestConfiguration
@EnableConfigurationProperties(TestTopicsProperties.class)
public class TestTopicConfig {
    private final TestTopicsProperties topics;

    public TestTopicConfig(TestTopicsProperties topics) {
        this.topics = topics;
    }

    @Bean
    public NewTopic orderCreatedTest() {
        return TopicBuilder
                .name(topics.orderCreated())
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic reservationReleasedTest() {
        return TopicBuilder
                .name(topics.reservationReleased())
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

    @Bean
    public NewTopic orderFulfilledTest() {
        return TopicBuilder
                .name(topics.orderFulfilled())
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic orderFulfillmentFailedTest() {
        return TopicBuilder
                .name(topics.orderFulfillmentFailed())
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic outboxEventTest() {
        return TopicBuilder
                .name(topics.outboxEvent())
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic stockCommittedTest() {
        return TopicBuilder
                .name(topics.stockCommitted())
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic stockCommitmentFailedTest() {
        return TopicBuilder
                .name(topics.stockCommitmentFailed())
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic categorySnapshotsTest() {
        return TopicBuilder
                .name(topics.categorySnapshots())
                .partitions(1)
                .replicas(1)
                .build();
    }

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
    public NewTopic warehouseFulfillmentCompletedTest() {
        return TopicBuilder
                .name(topics.warehouseFulfillmentCompleted())
                .partitions(1)
                .replicas(1)
                .build();
    }
}
