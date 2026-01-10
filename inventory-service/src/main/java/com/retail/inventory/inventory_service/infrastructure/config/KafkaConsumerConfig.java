package com.retail.inventory.inventory_service.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@EnableKafka
@Configuration
public class KafkaConsumerConfig {
    @Bean
    public ConsumerFactory<String, Envelope<?>> consumerFactory(
            KafkaProperties properties,
            ObjectMapper mapper
    ) {
        JsonDeserializer<Envelope<?>> deserializer = new JsonDeserializer<>(Envelope.class, mapper, false);
        deserializer.addTrustedPackages("*");
        deserializer.setRemoveTypeHeaders(false);
        deserializer.setUseTypeMapperForKey(false);

        return new DefaultKafkaConsumerFactory<>(
                minimalConsumerProps(properties),
                new StringDeserializer(),
                deserializer
        );
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, Envelope<?>> kafkaListenerContainerFactory(
            ConsumerFactory<String, Envelope<?>> consumerFactory
    ) {
        ConcurrentKafkaListenerContainerFactory<String, Envelope<?>> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        return factory;
    }

    private Map<String, Object> minimalConsumerProps(
            KafkaProperties properties
    ) {
        Map<String, Object> props = new HashMap<>();

        props.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                properties.getBootstrapServers()
        );
        props.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                properties.getConsumer().getGroupId()
        );

        return props;
    }
}
