package com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory;

import com.retail.inventory.inventory_service.infrastructure.messaging.producer.EventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.InventorySnapshot;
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
public class InventoryEventProducer extends EventProducer {
    private final KafkaTemplate<String, Envelope<?>> kafka;

    @Value("${spring.kafka.topics.inventorySnapshots}")
    private String topic;

    public InventoryEventProducer(KafkaTemplate<String, Envelope<?>> kafka, EventVersionRepository evRepo) {
        super(evRepo);
        this.kafka = kafka;
    }

    @Transactional
    public void publish(InventorySnapshot snapshot, EventType eventType) {
        EventLineItem event = incrementVersion(EventVersion.INVENTORY, snapshot.productSku());

        Envelope<InventorySnapshot> envelope = new Envelope<>(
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
