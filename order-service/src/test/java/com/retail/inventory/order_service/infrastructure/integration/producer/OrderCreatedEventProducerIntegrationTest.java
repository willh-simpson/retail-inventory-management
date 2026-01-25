package com.retail.inventory.order_service.infrastructure.integration.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.order_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.order_service.domain.model.order.OrderItem;
import com.retail.inventory.order_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.fulfillment.FulfillmentSnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.CategorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.InventorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.ProductSnapshotRepository;
import com.retail.inventory.order_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.order_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.order_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import com.retail.inventory.order_service.infrastructure.model.order.OrderCreatedEvent;
import com.retail.inventory.order_service.infrastructure.util.KafkaTestConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class OrderCreatedEventProducerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private OrderCreatedEventProducer producer;
    @Autowired
    private EventVersionRepository evRepo;
    @Autowired
    private ConsumerFactory<String, Envelope<?>> consumerFactory;
    @Autowired
    private ObjectMapper mapper;

    // if all mongo repositories aren't mocked then other tests will try to spin up real mongo and then crash
    @MockBean
    private CategorySnapshotRepository categorySnapshotRepo;
    @MockBean
    private InventorySnapshotRepository inventorySnapshotRepo;
    @MockBean
    private ProductSnapshotRepository productSnapshotRepo;
    @MockBean
    private FulfillmentSnapshotRepository fulfillmentSnapshotRepo;

    @Test
    void publish_success() {
        OrderCreatedEvent event = new OrderCreatedEvent(
                1L,
                "TEMPORARY",
                List.of(
                        new OrderItem(
                                "00589837",
                                5,
                                9.99
                        )
                ),
                0.0,
                Instant.now()
        );

        producer.publish(event);

        Envelope<?> envelope = KafkaTestConsumer.consumeOne(consumerFactory, topics.orderCreated());
        OrderCreatedEvent payload = mapper.convertValue(envelope.getPayload(), OrderCreatedEvent.class);

        assertThat(envelope.getEventType()).isEqualTo(EventType.ORDER_CREATED);
        assertThat(payload.orderId()).isEqualTo(1L);

        EventVersion ev = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.ORDER_CREATED,
                                "1"
                        )
                )
                .orElseThrow();
        assertThat(ev.getVersion()).isEqualTo(1L);
    }
}
