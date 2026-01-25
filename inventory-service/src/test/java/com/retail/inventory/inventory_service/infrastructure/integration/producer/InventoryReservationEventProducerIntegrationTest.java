package com.retail.inventory.inventory_service.infrastructure.integration.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.inventory_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.order.InventoryReservationEventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.order.InventoryReservationEvent;
import com.retail.inventory.inventory_service.infrastructure.util.KafkaTestConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class InventoryReservationEventProducerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private InventoryReservationEventProducer producer;
    @Autowired
    private EventVersionRepository evRepo;
    @Autowired
    private ConsumerFactory<String, Envelope<?>> consumerFactory;
    @Autowired
    private ObjectMapper mapper;

    @Test
    void publish_success() {
        InventoryReservationEvent event = new InventoryReservationEvent(
                1L,
                List.of(
                    new InventoryReservationEvent.ReservationLineItem(
                            "00589837",
                            5
                    )
                )
        );

        producer.publish(event);

        Envelope<?> envelope = KafkaTestConsumer.consumeOne(consumerFactory, topics.reservedInventory());
        InventoryReservationEvent payload = mapper.convertValue(envelope.getPayload(), InventoryReservationEvent.class);

        assertThat(envelope.getEventType()).isEqualTo(EventType.INVENTORY_RESERVED);
        assertThat(payload.orderId()).isEqualTo(1L);

        EventVersion ev = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.RESERVATION,
                                "1"
                        )
                )
                .orElseThrow();
        assertThat(ev.getVersion()).isEqualTo(1L);
    }
}
