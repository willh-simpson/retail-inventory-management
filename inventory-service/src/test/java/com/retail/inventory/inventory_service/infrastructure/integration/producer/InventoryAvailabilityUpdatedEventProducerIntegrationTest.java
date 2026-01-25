package com.retail.inventory.inventory_service.infrastructure.integration.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.inventory_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.InventoryAvailabilityUpdatedEventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.InventoryAvailabilityUpdatedEvent;
import com.retail.inventory.inventory_service.infrastructure.util.KafkaTestConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class InventoryAvailabilityUpdatedEventProducerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private InventoryAvailabilityUpdatedEventProducer producer;
    @Autowired
    private EventVersionRepository evRepo;
    @Autowired
    private ConsumerFactory<String, Envelope<?>> consumerFactory;
    @Autowired
    private ObjectMapper mapper;

    @Test
    void publish_success() {
        InventoryAvailabilityUpdatedEvent event = new InventoryAvailabilityUpdatedEvent(
                "00010001",
                5,
                6
        );

        producer.publish(event);

        Envelope<?> envelope = KafkaTestConsumer.consumeOne(consumerFactory, topics.inventoryAvailabilityUpdated());
        InventoryAvailabilityUpdatedEvent payload = mapper.convertValue(envelope.getPayload(), InventoryAvailabilityUpdatedEvent.class);

        assertThat(envelope.getEventType()).isEqualTo(EventType.INVENTORY_UPDATED);
        assertThat(payload.productSku()).isEqualTo("00010001");

        EventVersion ev = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.AVAILABILITY_UPDATED,
                                "00010001"
                        )
                )
                .orElseThrow();
        assertThat(ev.getVersion()).isEqualTo(1L);
    }
}
