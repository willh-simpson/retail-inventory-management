package com.retail.inventory.order_service.infrastructure.config;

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
    public NewTopic orderCreated() {
        return TopicBuilder
                .name(topics.orderCreated())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic orderFulfilled() {
        return TopicBuilder
                .name(topics.orderFulfilled())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic orderFulfillmentFailed() {
        return TopicBuilder
                .name(topics.orderFulfillmentFailed())
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic outboxEvent() {
        return TopicBuilder
                .name(topics.outboxEvent())
                .partitions(3)
                .replicas(1)
                .build();
    }
}
