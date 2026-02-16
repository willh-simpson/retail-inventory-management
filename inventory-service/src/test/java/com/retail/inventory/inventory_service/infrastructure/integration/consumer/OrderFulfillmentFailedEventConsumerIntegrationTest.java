package com.retail.inventory.inventory_service.infrastructure.integration.consumer;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.inventory_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.inventory_service.application.service.InventoryService;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;
import com.retail.inventory.inventory_service.domain.model.order.metadata.ReservationStatus;
import com.retail.inventory.inventory_service.domain.model.order.ReservedInventory;
import com.retail.inventory.inventory_service.domain.repository.inventory.CategoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.InventoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.ProductRepository;
import com.retail.inventory.inventory_service.domain.repository.order.ReservedInventoryRepository;
import com.retail.inventory.inventory_service.infrastructure.builder.TestEnvelopeFactory;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.inventory_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.inventory_service.infrastructure.model.fulfillment.OrderFulfillmentFailedEvent;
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
public class OrderFulfillmentFailedEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, Envelope<?>> kafka;
    @Autowired
    private TestTopicsProperties topics;
    @Autowired
    private ReservedInventoryRepository reserveRepo;
    @Autowired
    private InventoryService inventoryService;
    @Autowired
    private InventoryRepository inventoryRepo;
    @Autowired
    private CategoryRepository categoryRepo;
    @Autowired
    private ProductRepository productRepo;

    @Test
    void onFulfillmentFailed_success() {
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

        inventoryRepo.findByProductSku("00589837")
                .orElseGet(() ->
                        inventoryRepo.save(
                                new InventoryItem(
                                        product,
                                        10,
                                        "aisle 1",
                                        Instant.now()
                                )
                        )
                );

        inventoryService.reserveStock(
                new ReservationRequest(
                        1L,
                        List.of(
                                new ReservationRequest.ReservationLineItem(
                                        "00589837",
                                        5
                                )
                        )
                )
        );

        Envelope<OrderFulfillmentFailedEvent> envelope =
                TestEnvelopeFactory.orderFulfillmentFailed(
                        "test-failed-event-1",
                        "1",
                        "00589837",
                        5,
                        1L
                );

        kafka.send(topics.orderFulfillmentFailed(), "1", envelope);

        Awaitility
                .await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    InventoryItem processedItem = inventoryRepo.findByProductSku("00589837")
                            .orElseThrow();
                    assertThat(processedItem.getQuantity()).isEqualTo(10);
                    assertThat(inventoryService.getAvailableQuantity("00589837")).isEqualTo(10);

                    ReservedInventory reservedItem = reserveRepo.findByOrderId(1L).get(0);
                    assertThat(reservedItem.getStatus()).isEqualTo(ReservationStatus.RELEASED);
                });
    }
}
