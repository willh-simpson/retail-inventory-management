package com.retail.inventory.inventory_service.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.Map;

@Configuration
public class KafkaProducerConfig {

    @Bean
    public ProducerFactory<String, Envelope<?>> producerFactory(
            KafkaProperties properties,
            SslBundles sslBundles,
            ObjectMapper mapper
    ) {
        Map<String, Object> props = properties.buildProducerProperties(sslBundles);

        return new DefaultKafkaProducerFactory<>(
                props,
                new StringSerializer(),
                new JsonSerializer<>(mapper)
        );
    }

    @Bean
    public KafkaTemplate<String, Envelope<?>> kafkaTemplate(ProducerFactory<String, Envelope<?>> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }
}
