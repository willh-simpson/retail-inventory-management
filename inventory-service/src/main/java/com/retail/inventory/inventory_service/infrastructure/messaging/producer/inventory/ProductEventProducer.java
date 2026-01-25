package com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory;

import com.retail.inventory.inventory_service.infrastructure.messaging.producer.EventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.ProductSnapshot;
import com.retail.inventory.inventory_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
public class ProductEventProducer extends EventProducer {
    private final KafkaTemplate<String, Envelope<?>> kafka;

    @Value("${spring.kafka.topics.productSnapshots}")
    private String topic;

    public ProductEventProducer(KafkaTemplate<String, Envelope<?>> kafka, EventVersionRepository evRepo) {
        super(evRepo);
        this.kafka = kafka;
    }

    @Transactional
    public void publish(ProductSnapshot snapshot, EventType eventType) {
        EventLineItem event = incrementVersion(EventVersion.PRODUCT, snapshot.sku());

        Envelope<ProductSnapshot> envelope = new Envelope<>(
                UUID.randomUUID().toString(),
                eventType,
                event.aggregateKey(),
                event.version(),
                Instant.now(),
                snapshot
        );

        kafka.send(topic, event.aggregateKey(), envelope);
    }
}
