package com.retail.inventory.inventory_service.infrastructure.messaging.producer.order;


import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.EventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.order.InventoryReservationEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
public class InventoryReservationEventProducer extends EventProducer {
    private final KafkaTemplate<String, Envelope<?>> kafka;

    @Value("${spring.kafka.topics.reservedInventory}")
    private String topic;

    public InventoryReservationEventProducer(KafkaTemplate<String, Envelope<?>> kafka, EventVersionRepository evRepo) {
        super(evRepo);
        this.kafka = kafka;
    }

    @Transactional
    public void publish(InventoryReservationEvent reservation) {
        EventLineItem event = incrementVersion(EventVersion.RESERVATION, reservation.orderId().toString());

        Envelope<InventoryReservationEvent> envelope = new Envelope<>(
                UUID.randomUUID().toString(),
                EventType.INVENTORY_RESERVED,
                event.aggregateKey(),
                event.version(),
                Instant.now(),
                reservation
        );

        kafka.send(topic, event.aggregateKey(), envelope);
    }
}
