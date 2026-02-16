package com.retail.inventory.order_service.infrastructure.integration.consumer;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.order_service.infrastructure.event.model.ProcessedEvent;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.OrderItem;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import com.retail.inventory.order_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.order_service.domain.repository.order.OrderRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.fulfillment.FulfillmentSnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.CategorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.InventorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.ProductSnapshotRepository;
import com.retail.inventory.order_service.infrastructure.builder.TestEnvelopeFactory;
import com.retail.inventory.order_service.infrastructure.config.KafkaTopicsProperties;
import com.retail.inventory.order_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.order_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.order.OrderCreatedEventConsumer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.fulfillment.OrderFulfilledEventProducer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OutboxEventProducer;
import com.retail.inventory.order_service.infrastructure.model.order.OrderCreatedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
public class OrderCreatedEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, Envelope<?>> kafka;
    @Autowired
    private KafkaTopicsProperties topics;
    @Autowired
    private OrderRepository orderRepo;
    @Autowired
    private ProcessedEventRepository processedRepo;
    @Autowired
    private OrderCreatedEventConsumer consumer;

    // if all mongo repositories aren't mocked then other tests will try to spin up real mongo and then crash
    @MockBean
    private CategorySnapshotRepository categorySnapshotRepo;
    @MockBean
    private InventorySnapshotRepository inventorySnapshotRepo;
    @MockBean
    private ProductSnapshotRepository productSnapshotRepo;
    @MockBean
    private FulfillmentSnapshotRepository fulfillmentSnapshotRepo;

    /*
     * required mocks for startup
     */
    @MockBean
    private OrderFulfilledEventProducer orderFulfilledEventProducer;
    @MockBean
    private OrderCreatedEventProducer orderCreatedEventProducer;
    @MockBean
    private OutboxEventProducer outboxEventProducer;

    @Test
    void onOrderCreated_success() {
        Order order = orderRepo.save(
                new Order(
                        OrderStatus.CONFIRMED,
                        new ArrayList<>(
                                List.of(
                                        new OrderItem(
                                                "00010001",
                                                5,
                                                9.99
                                        )
                                )
                        )
                )
        );
        Envelope<OrderCreatedEvent> envelope =
                TestEnvelopeFactory.orderCreated(
                        "order-created-success",
                        order.getId().toString(),
                        "TEMPORARY",
                        "00010001",
                        5,
                        9.99,
                        9.99 * 5,
                        1L
                );

        kafka.send(topics.orderCreated(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    Order updated = orderRepo.findById(order.getId())
                            .orElseThrow();
                    assertThat(updated.getStatus()).isEqualTo(OrderStatus.FULFILLMENT_PROCESSED);
                });
    }

    @Test
    void onOrderCreated_ignoresDuplicateEvent() {
        Order order = orderRepo.save(
                new Order(
                        OrderStatus.FULFILLMENT_STARTED,
                        new ArrayList<>(
                                List.of(
                                        new OrderItem(
                                                "00020002",
                                                5,
                                                9.99
                                        )
                                )
                        )
                )
        );
        processedRepo.save(
                new ProcessedEvent(
                        "order-created-duplicate",
                        EventType.ORDER_CREATED.name(),
                        "ORDER_CREATED:" + order.getId()
                )
        );

        Envelope<OrderCreatedEvent> envelope =
                TestEnvelopeFactory.orderCreated(
                        "order-created-duplicate",
                        order.getId().toString(),
                        "TEMPORARY",
                        "00020002",
                        5,
                        9.99,
                        9.99 * 5,
                        1L
                );

        kafka.send(topics.orderCreated(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    Order processed = orderRepo.findById(order.getId())
                            .orElseThrow();
                    assertThat(processed.getStatus()).isEqualTo(OrderStatus.FULFILLMENT_STARTED);
                });
    }

    @Test
    void onOrderCreated_ignoresStaleEvent() {
        Order order = orderRepo.save(
                new Order(
                        OrderStatus.CONFIRMED,
                        new ArrayList<>(
                                List.of(
                                        new OrderItem(
                                                "00030003",
                                                10,
                                                9.99
                                        )
                                )
                        )
                )
        );

        Envelope<OrderCreatedEvent> oldEnvelope =
                TestEnvelopeFactory.orderCreated(
                        "order-created-stale-1",
                        order.getId().toString(),
                        "TEMPORARY",
                        "00030003",
                        5,
                        9.99,
                        9.99 * 5,
                        1L
                );
        Envelope<OrderCreatedEvent> newEnvelope =
                TestEnvelopeFactory.orderCreated(
                        "order-created-stale-2",
                        order.getId().toString(),
                        "TEMPORARY",
                        "00030003",
                        10,
                        9.99,
                        9.99 * 10,
                        2L
                );

        kafka.send(topics.orderCreated(), "1", newEnvelope);
        kafka.send(topics.orderCreated(), "1", oldEnvelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    Order updated = orderRepo.findByIdWithItems(order.getId())
                            .orElseThrow();
                    assertThat(updated.getStatus()).isEqualTo(OrderStatus.FULFILLMENT_PROCESSED);
                    assertThat(updated.getItems()).hasSize(1);

                    OrderItem item = updated.getItems().get(0);
                    assertThat(item.getQuantity()).isEqualTo(10);
                    assertThat(item.getTotal()).isEqualTo(9.99 * 10);
                });
    }
}
