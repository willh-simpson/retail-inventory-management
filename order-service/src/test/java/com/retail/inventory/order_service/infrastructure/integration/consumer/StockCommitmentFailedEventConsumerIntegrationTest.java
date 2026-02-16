package com.retail.inventory.order_service.infrastructure.integration.consumer;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.order_service.application.service.fulfillment.FulfillmentService;
import com.retail.inventory.order_service.application.service.order.OrderService;
import com.retail.inventory.order_service.application.service.order.RetryService;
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
import com.retail.inventory.order_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.order_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.order_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.fulfillment.StockCommitmentFailedEventConsumer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.fulfillment.OrderFulfilledEventProducer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OutboxEventProducer;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.StockCommitmentFailedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class StockCommitmentFailedEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, Envelope<?>> kafka;
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private OrderRepository orderRepo;
    @Autowired
    private ProcessedEventRepository processedRepo;
    @Autowired
    private StockCommitmentFailedEventConsumer consumer;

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
    private FulfillmentService fulfillmentService;
    @MockBean
    private OrderService orderService;
    @MockBean
    private RetryService retryService;
    @MockBean
    private OrderFulfilledEventProducer orderFulfilledEventProducer;
    @MockBean
    private OrderCreatedEventProducer orderCreatedEventProducer;
    @MockBean
    private OutboxEventProducer outboxEventProducer;

    @Test
    void onStockCommitmentFailed_success() {
        Order order = orderRepo.save(
                new Order(
                        OrderStatus.FULFILLMENT_PROCESSED,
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
        Envelope<StockCommitmentFailedEvent> envelope =
                TestEnvelopeFactory.stockCommitmentFailed(
                        "stock-failed-success",
                        order.getId().toString(),
                        StockCommitmentFailedEvent.INSUFFICIENT_INVENTORY,
                        1L
                );

        kafka.send(topics.stockCommitmentFailed(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    Order committed = orderRepo.findById(order.getId())
                            .orElseThrow();
                    assertThat(committed.getStatus()).isEqualTo(OrderStatus.FULFILLMENT_FAILED);
                });
    }

    @Test
    void onStockCommitmentFailed_ignoresDuplicateEvent() {
        Order order = orderRepo.save(
                new Order(
                        OrderStatus.FULFILLMENT_FAILED,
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
                        "stock-failed-duplicate",
                        EventType.INVENTORY_COMMITMENT_FAILED.name(),
                        "COMMITMENT_FAILED:" + order.getId()
                )
        );
        long processedRepoCount = processedRepo.count();

        Envelope<StockCommitmentFailedEvent> envelope =
                TestEnvelopeFactory.stockCommitmentFailed(
                        "stock-failed-duplicate",
                        order.getId().toString(),
                        StockCommitmentFailedEvent.INSUFFICIENT_INVENTORY,
                        1L
                );

        kafka.send(topics.stockCommitmentFailed(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    Order processed = orderRepo.findById(order.getId())
                            .orElseThrow();
                    assertThat(processed.getStatus()).isEqualTo(OrderStatus.FULFILLMENT_FAILED);
                    assertThat(processedRepo.count()).isEqualTo(processedRepoCount);
                });
    }

    @Test
    void onStockCommitmentFailed_ignoresStaleEvent() {
        Order order = orderRepo.save(
                new Order(
                        OrderStatus.FULFILLMENT_PROCESSED,
                        new ArrayList<>(
                                List.of(
                                        new OrderItem(
                                                "0003003",
                                                5,
                                                9.99
                                        )
                                )
                        )
                )
        );

        Envelope<StockCommitmentFailedEvent> oldEnvelope =
                TestEnvelopeFactory.stockCommitmentFailed(
                        "stock-failed-stale-1",
                        order.getId().toString(),
                        StockCommitmentFailedEvent.INSUFFICIENT_INVENTORY,
                        1L
                );
        Envelope<StockCommitmentFailedEvent> newEnvelope =
                TestEnvelopeFactory.stockCommitmentFailed(
                        "stock-failed-stale-2",
                        order.getId().toString(),
                        StockCommitmentFailedEvent.ITEMS_NOT_FOUND,
                        2L
                );

        kafka.send(topics.stockCommitmentFailed(), "1", newEnvelope);
        kafka.send(topics.stockCommitmentFailed(), "1", oldEnvelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    Order processed = orderRepo.findById(order.getId())
                            .orElseThrow();
                    assertThat(processed.getStatus()).isEqualTo(OrderStatus.FULFILLMENT_FAILED);

                    assertThat(processedRepo.existsById("stock-failed-stale-1")).isTrue();
                    assertThat(processedRepo.existsById("stock-failed-stale-2")).isTrue();
                });
    }
}
