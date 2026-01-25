package com.retail.inventory.order_service.infrastructure.integration.consumer;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.order_service.api.dto.inventory.InventorySnapshotDto;
import com.retail.inventory.order_service.application.service.fulfillment.FulfillmentService;
import com.retail.inventory.order_service.application.service.order.OrderService;
import com.retail.inventory.order_service.application.service.order.RetryService;
import com.retail.inventory.order_service.domain.model.document.inventory.InventorySnapshot;
import com.retail.inventory.order_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.fulfillment.FulfillmentSnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.CategorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.InventorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.ProductSnapshotRepository;
import com.retail.inventory.order_service.infrastructure.builder.TestEnvelopeFactory;
import com.retail.inventory.order_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.order_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.order_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.inventory.InventoryEventConsumer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.fulfillment.OrderFulfilledEventProducer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OutboxEventProducer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@Import(TestTopicConfig.class)
public class InventoryEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, Envelope<?>> kafka;
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private ProcessedEventRepository processedRepo;
    @Autowired
    private InventoryEventConsumer consumer;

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
    void onInventorySnapshotReceived_success() {
        when(inventorySnapshotRepo.existsByProductSku("00010001"))
                .thenReturn(false);

        Envelope<InventorySnapshotDto> envelope =
                TestEnvelopeFactory.inventorySnapshot(
                        "inv-snapshot-success",
                        "00010001",
                        5,
                        1L
                );

        kafka.send(topics.inventorySnapshots(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() ->
                    verify(inventorySnapshotRepo).save(
                            argThat(snapshot ->
                                    snapshot.getProductSku().equals("00010001") &&
                                            snapshot.getQuantity() == 5
                            )
                    )
                );
    }

    @Test
    void onInventorySnapshotReceived_ignoresDuplicateEvent() {
        when(inventorySnapshotRepo.existsByProductSku("00020002"))
                .thenReturn(false)
                .thenReturn(true);

        Envelope<InventorySnapshotDto> envelope =
                TestEnvelopeFactory.inventorySnapshot(
                        "inv-snapshot-duplicate",
                        "00020002",
                        5,
                        1L
                );

        kafka.send(topics.inventorySnapshots(), "1", envelope);
        kafka.send(topics.inventorySnapshots(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() ->
                    verify(inventorySnapshotRepo, times(1)).save(any(InventorySnapshot.class))
                );
    }

    @Test
    void onInventorySnapshotReceived_ignoresStaleEvent() {
        InventorySnapshot existing = new InventorySnapshot(
                "00030003",
                5,
                "aisle 1",
                Instant.now(),
                2L
        );
        when(inventorySnapshotRepo.findByProductSku("00030003"))
                .thenReturn(Optional.of(existing));

        Envelope<InventorySnapshotDto> oldEnvelope =
                TestEnvelopeFactory.inventorySnapshot(
                        "inv-snapshot-stale-1",
                        "00030003",
                        5,
                        1L
                );
        Envelope<InventorySnapshotDto> newEnvelope =
                TestEnvelopeFactory.inventorySnapshot(
                        "inv-snapshot-stale-2",
                        "00030003",
                        10,
                        2L
                );

        kafka.send(topics.inventorySnapshots(), "1", newEnvelope);
        kafka.send(topics.inventorySnapshots(), "1", oldEnvelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    verify(inventorySnapshotRepo).save(
                            argThat(snapshot ->
                                    snapshot.getQuantity() == 10
                            )
                    );

                    verify(inventorySnapshotRepo, never()).save(
                            argThat(snapshot ->
                                    snapshot.getQuantity() == 5
                            )
                    );
                });
    }
}
