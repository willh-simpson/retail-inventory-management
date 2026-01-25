package com.retail.inventory.order_service.infrastructure.integration.consumer;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.order_service.api.dto.inventory.ProductSnapshotDto;
import com.retail.inventory.order_service.application.service.fulfillment.FulfillmentService;
import com.retail.inventory.order_service.application.service.order.OrderService;
import com.retail.inventory.order_service.application.service.order.RetryService;
import com.retail.inventory.order_service.domain.model.document.inventory.ProductSnapshot;
import com.retail.inventory.order_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.fulfillment.FulfillmentSnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.CategorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.InventorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.ProductSnapshotRepository;
import com.retail.inventory.order_service.infrastructure.builder.TestEnvelopeFactory;
import com.retail.inventory.order_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.order_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.order_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.inventory.ProductEventConsumer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.fulfillment.OrderFulfilledEventProducer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OutboxEventProducer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@Import(TestTopicConfig.class)
public class ProductEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, Envelope<?>> kafka;
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private ProcessedEventRepository processedRepo;
    @Autowired
    private ProductEventConsumer consumer;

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
    void onProductSnapshotReceived_success() {
        when(productSnapshotRepo.existsBySku("00010001"))
                .thenReturn(false);

        Envelope<ProductSnapshotDto> envelope =
                TestEnvelopeFactory.productSnapshot(
                        "pro-snapshot-success",
                        "00010001",
                        9.99,
                        1L
                );

        kafka.send(topics.productSnapshots(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() ->
                    verify(productSnapshotRepo).save(
                            argThat(snapshot ->
                                    snapshot.getSku().equals("00010001") &&
                                            snapshot.getPrice() == 9.99
                            )
                    )
                );
    }

    @Test
    void onProductSnapshotReceived_ignoresDuplicateEvent() {
        when(productSnapshotRepo.existsBySku("00020002"))
                .thenReturn(false)
                .thenReturn(true);

        Envelope<ProductSnapshotDto> envelope =
                TestEnvelopeFactory.productSnapshot(
                        "pro-snapshot-duplicate",
                        "00020002",
                        9.99,
                        1L
                );

        kafka.send(topics.productSnapshots(), "1", envelope);
        kafka.send(topics.productSnapshots(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() ->
                    verify(productSnapshotRepo, times(1)).save(any(ProductSnapshot.class))
                );
    }

    @Test
    void onProductSnapshotReceived_ignoresStaleEvent() {
        ProductSnapshot existing = new ProductSnapshot(
                "00030003",
                "test",
                "test desc",
                9.99,
                Map.of(
                        "category", "test cat"
                ),
                2L
        );
        when(productSnapshotRepo.findBySku("00030003"))
                .thenReturn(Optional.of(existing));

        Envelope<ProductSnapshotDto> oldEnvelope =
                TestEnvelopeFactory.productSnapshot(
                        "pro-snapshot-stale-1",
                        "00030003",
                        9.99,
                        1L
                );
        Envelope<ProductSnapshotDto> newEnvelope =
                TestEnvelopeFactory.productSnapshot(
                        "pro-snapshot-stale-2",
                        "00030003",
                        19.99,
                        2L
                );

        kafka.send(topics.productSnapshots(), "1", newEnvelope);
        kafka.send(topics.productSnapshots(), "1", oldEnvelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    verify(productSnapshotRepo).save(
                            argThat(snapshot ->
                                    snapshot.getPrice() == 19.99
                            )
                    );

                    verify(productSnapshotRepo, never()).save(
                            argThat(snapshot ->
                                    snapshot.getPrice() == 9.99
                            )
                    );
                });
    }
}
