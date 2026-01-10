package com.retail.inventory.inventory_service.infrastructure.util;

import com.retail.inventory.common.messaging.Envelope;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class KafkaTestConsumer {

    public static Envelope<?> consumeOne(
            ConsumerFactory<String, Envelope<?>> baseConsumerFactory,
            String topic
    ) {
        Map<String, Object> props = new HashMap<>(baseConsumerFactory.getConfigurationProperties());
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, Envelope.class);
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        DefaultKafkaConsumerFactory<String, Envelope<?>> testFactory = new DefaultKafkaConsumerFactory<>(props);

        String groupId = "test-consumer-" + UUID.randomUUID();

        Consumer<String, Envelope<?>> consumer = testFactory.createConsumer(groupId);
        consumer.subscribe(Collections.singleton(topic));

        AtomicReference<Envelope<?>> result = new AtomicReference<>();

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    ConsumerRecords<String, Envelope<?>> records = consumer.poll(Duration.ofMillis(500));

                    for (ConsumerRecord<String, Envelope<?>> record : records) {
                        result.set(record.value());
                        return;
                    }

                    throw new AssertionError("No Kafka records present");
                });

        consumer.close();

        return result.get();
    }
}
