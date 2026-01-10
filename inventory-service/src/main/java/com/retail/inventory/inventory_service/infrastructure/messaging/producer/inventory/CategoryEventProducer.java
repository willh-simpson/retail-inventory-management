package com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory;

import com.retail.inventory.inventory_service.infrastructure.messaging.producer.EventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.CategorySnapshot;
import com.retail.inventory.inventory_service.domain.model.event.EventVersion;
import com.retail.inventory.inventory_service.domain.repository.event.EventVersionRepository;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class CategoryEventProducer extends EventProducer {
    private final KafkaTemplate<String, Envelope<?>> kafka;

    @Value("${spring.kafka.topics.categorySnapshots}")
    private String topic;

    public CategoryEventProducer(KafkaTemplate<String, Envelope<?>> kafka, EventVersionRepository evRepo) {
        super(evRepo);
        this.kafka = kafka;
    }

    @Transactional
    public void publish(CategorySnapshot payload) {
        EventLineItem event = incrementVersion(EventVersion.CATEGORY, payload.name());

        // wrap payload in envelope
        Envelope<CategorySnapshot> envelope = new Envelope<>(
                UUID.randomUUID().toString(),
                EventType.CATEGORY_UPDATED,
                event.aggregateKey(),
                event.version(),
                Instant.now(),
                payload
        );

        kafka.send(topic, event.aggregateKey(), envelope);
    }
}
