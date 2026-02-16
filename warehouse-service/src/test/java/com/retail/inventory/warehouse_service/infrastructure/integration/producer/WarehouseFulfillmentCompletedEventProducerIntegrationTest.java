package com.retail.inventory.warehouse_service.infrastructure.integration.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.warehouse_service.infrastructure.config.KafkaTopicsProperties;
import com.retail.inventory.warehouse_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.warehouse_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.warehouse_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.warehouse_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.warehouse_service.infrastructure.messaging.producer.fulfillment.WarehouseFulfillmentCompletedEventProducer;
import com.retail.inventory.warehouse_service.infrastructure.model.fulfillment.WarehouseFulfillmentCompletedEvent;
import com.retail.inventory.warehouse_service.infrastructure.util.KafkaTestConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class WarehouseFulfillmentCompletedEventProducerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTopicsProperties topics;
    @Autowired
    private ConsumerFactory<String, Envelope<?>> consumerFactory;

    @Autowired
    private WarehouseFulfillmentCompletedEventProducer producer;
    @Autowired
    private EventVersionRepository evRepo;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void publish_success() {
        WarehouseFulfillmentCompletedEvent event =
                new WarehouseFulfillmentCompletedEvent(
                        "manifest-1",
                        "store-1",
                        LocalDate.now(),
                        List.of()
                );

        producer.publish(event);

        Envelope<?> envelope =
                KafkaTestConsumer.consumeOne(
                        consumerFactory,
                        topics.warehouseFulfillmentCompleted()
                );

        assertThat(envelope.getEventType())
                .isEqualTo(EventType.WAREHOUSE_FULFILLMENT_COMPLETED);

        WarehouseFulfillmentCompletedEvent payload =
                mapper.convertValue(envelope.getPayload(), WarehouseFulfillmentCompletedEvent.class);

        assertThat(payload.storeId()).isEqualTo("store-1");

        EventVersion version =
                evRepo.findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.FULFILLMENT,
                                "store-1-" + event.orderDate()
                        )
                ).orElseThrow();

        assertThat(version.getVersion()).isEqualTo(1L);
    }
}
