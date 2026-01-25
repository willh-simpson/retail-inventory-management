package com.retail.inventory.inventory_service.infrastructure.integration.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.inventory_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.order.ReservationReleasedEventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.order.ReservationReleasedEvent;
import com.retail.inventory.inventory_service.infrastructure.util.KafkaTestConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class ReservationReleasedEventProducerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private ReservationReleasedEventProducer producer;
    @Autowired
    private EventVersionRepository evRepo;
    @Autowired
    private ConsumerFactory<String, Envelope<?>> consumerFactory;
    @Autowired
    private ObjectMapper mapper;

    @Test
    void publish_success() {
        EventVersion before = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.RESERVATION_RELEASED,
                                "1"
                        )
                )
                .orElseThrow();

        producer.publish(1L, "FAILED");

        Envelope<?> envelope = KafkaTestConsumer.consumeOne(consumerFactory, topics.reservationReleased());
        ReservationReleasedEvent payload = mapper.convertValue(envelope.getPayload(), ReservationReleasedEvent.class);

        assertThat(envelope.getEventType()).isEqualTo(EventType.INVENTORY_RESERVATION_RELEASED);
        assertThat(payload.orderId()).isEqualTo(1L);
        assertThat(payload.reason()).isEqualTo("FAILED");

        EventVersion after = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.RESERVATION_RELEASED,
                                "1"
                        )
                )
                .orElseThrow();
        assertThat(after.getVersion()).isEqualTo(before.getVersion() + 1);
    }
}
