package com.retail.inventory.order_service.infrastructure.integration.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.order_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.order_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.fulfillment.FulfillmentSnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.CategorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.InventorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.ProductSnapshotRepository;
import com.retail.inventory.order_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.order_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.order_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.order_service.infrastructure.messaging.producer.fulfillment.OrderFulfilledEventProducer;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.OrderFulfilledEvent;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.OrderFulfillmentFailedEvent;
import com.retail.inventory.order_service.infrastructure.util.KafkaTestConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class OrderFulfilledEventProducerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private OrderFulfilledEventProducer producer;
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
    void publish_fulfilled_success() {
        OrderFulfilledEvent event = new OrderFulfilledEvent(
                "1",
                "1"
        );

        producer.publish(event);

        Envelope<?> envelope = KafkaTestConsumer.consumeOne(consumerFactory, topics.orderFulfilled());
        OrderFulfilledEvent payload = mapper.convertValue(envelope.getPayload(), OrderFulfilledEvent.class);

        assertThat(envelope.getEventType()).isEqualTo(EventType.ORDER_FULFILLED);
        assertThat(payload.orderId()).isEqualTo("1");

        EventVersion ev = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.ORDER_FULFILLED,
                                "1"
                        )
                )
                .orElseThrow();
        assertThat(ev.getVersion()).isEqualTo(1L);
    }

    @Test
    void publish_fulfillmentFailed_success() {
        OrderFulfillmentFailedEvent event = new OrderFulfillmentFailedEvent(
                "1",
                "insufficient inventory"
        );

        producer.publish(event);

        Envelope<?> envelope = KafkaTestConsumer.consumeOne(consumerFactory, topics.orderFulfillmentFailed());
        OrderFulfillmentFailedEvent payload = mapper.convertValue(envelope.getPayload(), OrderFulfillmentFailedEvent.class);

        assertThat(envelope.getEventType()).isEqualTo(EventType.ORDER_FULFILLMENT_FAILED);
        assertThat(payload.orderId()).isEqualTo("1");

        EventVersion ev = evRepo
                .findById(
                        EventVersion.makeAggregateKey(
                                EventVersion.ORDER_FULFILLMENT_FAILED,
                                "1"
                        )
                )
                .orElseThrow();
        assertThat(ev.getVersion()).isEqualTo(1L);
    }
}
