package com.retail.inventory.warehouse_service.infrastructure.config;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@RequiredArgsConstructor
@TestConfiguration
@EnableConfigurationProperties(TestTopicsProperties.class)
public class TestTopicConfig {
    private final TestTopicsProperties topics;

    @Bean
    public NewTopic warehouseFulfillmentCompletedTest() {
        return TopicBuilder
                .name(topics.warehouseFulfillmentCompleted())
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic orderManifestSubmittedTest() {
        return TopicBuilder
                .name(topics.orderManifestSubmitted())
                .partitions(1)
                .replicas(1)
                .build();
    }
}
