package com.retail.inventory.warehouse_service.infrastructure.messaging.producer.manifest;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.warehouse_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.warehouse_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.warehouse_service.infrastructure.messaging.producer.EventProducer;
import com.retail.inventory.warehouse_service.infrastructure.model.manifest.OrderManifestSubmittedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
public class OrderManifestSubmittedEventProducer extends EventProducer {
    private final KafkaTemplate<String, Envelope<?>> kafka;

    @Value("${spring.kafka.topics.orderManifestSubmitted}")
    private String topic;

    public OrderManifestSubmittedEventProducer(
            EventVersionRepository evRepo,
            KafkaTemplate<String, Envelope<?>> kafka
    ) {
        super(evRepo);
        this.kafka = kafka;
    }

    @Transactional
    public void publish(OrderManifestSubmittedEvent manifest) {
        EventLineItem event = incrementVersion(
                EventVersion.ORDER_MANIFEST,
                manifest.storeId() + "-" + manifest.orderDate()
        );

        Envelope<OrderManifestSubmittedEvent> envelope = new Envelope<>(
                UUID.randomUUID().toString(),
                EventType.WAREHOUSE_ORDER_MANIFEST_SUBMITTED,
                event.aggregateKey(),
                event.version(),
                Instant.now(),
                manifest
        );

        kafka.send(topic, event.aggregateKey(), envelope);
    }
}
