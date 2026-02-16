package com.retail.inventory.warehouse_service.infrastructure.messaging.producer.fulfillment;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.warehouse_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.warehouse_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.warehouse_service.infrastructure.messaging.producer.EventProducer;
import com.retail.inventory.warehouse_service.infrastructure.model.fulfillment.WarehouseFulfillmentCompletedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
public class WarehouseFulfillmentCompletedEventProducer extends EventProducer {
    private final KafkaTemplate<String, Envelope<?>> kafka;

    @Value("${spring.kafka.topics.warehouseFulfillmentCompleted}")
    private String topic;

    public WarehouseFulfillmentCompletedEventProducer(
            EventVersionRepository evRepo,
            KafkaTemplate<String, Envelope<?>> kafka
    ) {
        super(evRepo);
        this.kafka = kafka;
    }

    @Transactional
    public void publish(WarehouseFulfillmentCompletedEvent fulfillment) {
        EventLineItem event = incrementVersion(
                EventVersion.FULFILLMENT,
                fulfillment.storeId() + "-" + fulfillment.orderDate()
        );

        Envelope<WarehouseFulfillmentCompletedEvent> envelope = new Envelope<>(
                UUID.randomUUID().toString(),
                EventType.WAREHOUSE_FULFILLMENT_COMPLETED,
                event.aggregateKey(),
                event.version(),
                Instant.now(),
                fulfillment
        );

        kafka.send(topic, event.aggregateKey(), envelope);
    }
}
