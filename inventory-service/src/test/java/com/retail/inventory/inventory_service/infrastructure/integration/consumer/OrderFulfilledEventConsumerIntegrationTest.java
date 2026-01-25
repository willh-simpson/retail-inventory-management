package com.retail.inventory.inventory_service.infrastructure.integration.consumer;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.inventory_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.inventory_service.application.service.InventoryService;
import com.retail.inventory.inventory_service.infrastructure.event.model.ProcessedEvent;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;
import com.retail.inventory.inventory_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.CategoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.InventoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.ProductRepository;
import com.retail.inventory.inventory_service.infrastructure.builder.TestEnvelopeFactory;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.inventory_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.inventory_service.infrastructure.model.fulfillment.OrderFulfilledEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.time.Instant;
import java.util.List;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class OrderFulfilledEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, Envelope<?>> kafka;
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private InventoryRepository inventoryRepo;
    @Autowired
    private ProductRepository productRepo;
    @Autowired
    private CategoryRepository categoryRepo;
    @Autowired
    private ProcessedEventRepository processedRepo;

    private void setupInventory(
            Long orderId,
            int initialQuantity,
            int reservedQuantity
    ) {
        Category category = categoryRepo.save(
                new Category(
                        "test cat",
                        "test desc"
                )
        );
        Product product = productRepo.save(
                new Product(
                        "00589837",
                        "test",
                        "test desc",
                        9.99,
                        category
                )
        );

        inventoryRepo.deleteAll();
        inventoryRepo.findByProductSku("00589837")
                .orElseGet(() ->
                        inventoryRepo.save(
                                new InventoryItem(
                                        product,
                                        initialQuantity,
                                        "aisle 1",
                                        Instant.now()
                                )
                        )
                );

        inventoryService.reserveStock(
                new ReservationRequest(
                        orderId,
                        List.of(
                                new ReservationRequest.ReservationLineItem(
                                        "00589837",
                                        reservedQuantity
                                )
                        )
                )
        );
    }

    @Test
    void onOrderFulfilled_success() throws Exception {
        setupInventory(
                1L,
                5,
                3
        );

        Envelope<OrderFulfilledEvent> envelope =
                TestEnvelopeFactory.orderFulfilled(
                        "successful-event-1",
                        "1",
                        "00589837",
                        3,
                        1L
                );

        kafka.send(topics.orderFulfilled(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    InventoryItem processedItem = inventoryRepo.findByProductSku("00589837")
                            .orElseThrow();
                    assertThat(processedItem.getQuantity()).isEqualTo(2);

                    ProcessedEvent processedEvent = processedRepo.findAll().get(0);
                    assertThat(processedEvent.getEventType()).isEqualTo("ORDER_FULFILLED");
                    assertThat(processedEvent.getAggregateKey()).isEqualTo("ORDER_FULFILLED:1");
                });
    }

    @Test
    void onOrderFulfilled_ignoresDuplicateEvent() {
        setupInventory(
                2L,
                5,
                3
        );

        Envelope<OrderFulfilledEvent> envelope =
                TestEnvelopeFactory.orderFulfilled(
                        "duplicate-event-1",
                        "2",
                        "00589837",
                        3,
                        1L
                );

        kafka.send(topics.orderFulfilled(), "1", envelope);
        kafka.send(topics.orderFulfilled(), "1", envelope);

        Awaitility
                .await()
                .untilAsserted(() -> {
                    assertThat(processedRepo.existsById(envelope.getEventId())).isTrue();

                    InventoryItem item = inventoryRepo.findByProductSku("00589837").orElseThrow();
                    assertThat(item.getQuantity()).isEqualTo(2);
                });
    }

    @Test
    void onOrderFulfilled_ignoresStaleEvent() {
        setupInventory(
                3L,
                20,
                5
        );
        setupInventory(
                3L,
                20,
                8
        );

        Envelope<OrderFulfilledEvent> older =
                TestEnvelopeFactory.orderFulfilled(
                        "stale-event-1",
                        "3",
                        "00589837",
                        5,
                        1L
                );
        Envelope<OrderFulfilledEvent> newer =
                TestEnvelopeFactory.orderFulfilled(
                        "stale-event-2",
                        "3",
                        "00589837",
                        8,
                        2L
                );

        kafka.send(topics.orderFulfilled(), "2", newer);
        kafka.send(topics.orderFulfilled(), "1", older);

        Awaitility
                .await()
                .untilAsserted(() -> {
                    assertThat(processedRepo.existsById(newer.getEventId())).isTrue();
                    assertThat(processedRepo.existsById(older.getEventId())).isTrue();

                    InventoryItem item = inventoryRepo.findByProductSku("00589837").orElseThrow();
                    assertThat(item.getQuantity()).isEqualTo(12);
                });
    }
}
