package com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.EventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.InventoryAvailabilityUpdatedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
public class InventoryAvailabilityUpdatedEventProducer extends EventProducer {
    private final KafkaTemplate<String, Envelope<?>> kafka;

    @Value("${spring.kafka.topics.inventoryAvailabilityUpdated}")
    private String topic;

    public InventoryAvailabilityUpdatedEventProducer(
            KafkaTemplate<String, Envelope<?>> kafka,
            EventVersionRepository evRepo
    ) {
        super(evRepo);
        this.kafka = kafka;
    }

    @Transactional
    public void publish(InventoryAvailabilityUpdatedEvent event) {
        EventLineItem eventItem = incrementVersion(EventVersion.AVAILABILITY_UPDATED, event.productSku());

        Envelope<InventoryAvailabilityUpdatedEvent> envelope = new Envelope<>(
                UUID.randomUUID().toString(),
                EventType.INVENTORY_UPDATED,
                eventItem.aggregateKey(),
                eventItem.version(),
                Instant.now(),
                event
        );

        kafka.send(topic, eventItem.aggregateKey(), envelope);
    }
}
