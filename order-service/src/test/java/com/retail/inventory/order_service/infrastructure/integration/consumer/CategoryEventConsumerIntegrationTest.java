package com.retail.inventory.order_service.infrastructure.integration.consumer;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.order_service.api.dto.inventory.CategorySnapshotDto;
import com.retail.inventory.order_service.application.service.fulfillment.FulfillmentService;
import com.retail.inventory.order_service.application.service.order.OrderService;
import com.retail.inventory.order_service.application.service.order.RetryService;
import com.retail.inventory.order_service.domain.model.document.inventory.CategorySnapshot;
import com.retail.inventory.order_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.fulfillment.FulfillmentSnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.CategorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.InventorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.ProductSnapshotRepository;
import com.retail.inventory.order_service.infrastructure.builder.TestEnvelopeFactory;
import com.retail.inventory.order_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.order_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.order_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.inventory.CategoryEventConsumer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.fulfillment.OrderFulfilledEventProducer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OutboxEventProducer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@Import(TestTopicConfig.class)
public class CategoryEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, Envelope<?>> kafka;
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private ProcessedEventRepository processedRepo;
    @Autowired
    private CategoryEventConsumer consumer;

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
    void onCategorySnapshotReceived_success() {
        when(categorySnapshotRepo.existsByName("test cat"))
                .thenReturn(false);

        Envelope<CategorySnapshotDto> envelope =
                TestEnvelopeFactory.categorySnapshot(
                        "cat-snapshot-success",
                        "success",
                        "test desc",
                        1L
                );

        kafka.send(topics.categorySnapshots(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    verify(categorySnapshotRepo).save(
                            argThat(snapshot ->
                                    snapshot.getName().equals("success") &&
                                            snapshot.getDescription().equals("test desc")
                            )
                    );
                });
    }

    @Test
    void onCategorySnapshotReceived_ignoresDuplicateEvent() {
        when(categorySnapshotRepo.existsByName("duplicate"))
                .thenReturn(false)
                .thenReturn(true);

        Envelope<CategorySnapshotDto> envelope =
                TestEnvelopeFactory.categorySnapshot(
                        "cat-snapshot-duplicate",
                        "duplicate",
                        "test desc",
                        1L
                );

        kafka.send(topics.categorySnapshots(), "1", envelope);
        kafka.send(topics.categorySnapshots(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() ->
                    verify(categorySnapshotRepo, times(1)).save(any(CategorySnapshot.class))
                );
    }

    @Test
    void onCategorySnapshotReceived_ignoresStaleEvent() {
        CategorySnapshot existing = new CategorySnapshot(
                "stale",
                "test desc 2",
                2L
        );
        when(categorySnapshotRepo.findByName("stale"))
                .thenReturn(Optional.of(existing));

        Envelope<CategorySnapshotDto> oldEnvelope =
                TestEnvelopeFactory.categorySnapshot(
                        "cat-snapshot-stale-1",
                        "stale",
                        "test desc 1",
                        1L
                );
        Envelope<CategorySnapshotDto> newEnvelope =
                TestEnvelopeFactory.categorySnapshot(
                        "cat-snapshot-stale-2",
                        "stale",
                        "test desc 2",
                        2L
                );

        kafka.send(topics.categorySnapshots(), "1", newEnvelope);
        kafka.send(topics.categorySnapshots(), "1", oldEnvelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    verify(categorySnapshotRepo).save(
                            argThat(snapshot ->
                                    snapshot.getDescription().equals("test desc 2")
                            )
                    );

                    verify(categorySnapshotRepo, never()).save(
                            argThat(snapshot ->
                                    snapshot.getDescription().equals("test desc 1")
                            )
                    );
                });
    }
}
