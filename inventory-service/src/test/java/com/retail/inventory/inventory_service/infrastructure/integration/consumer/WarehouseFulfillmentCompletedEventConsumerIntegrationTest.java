package com.retail.inventory.inventory_service.infrastructure.integration.consumer;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;
import com.retail.inventory.inventory_service.domain.repository.inventory.CategoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.InventoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.ProductRepository;
import com.retail.inventory.inventory_service.infrastructure.builder.TestEnvelopeFactory;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.inventory_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.inventory_service.infrastructure.event.model.ProcessedEvent;
import com.retail.inventory.inventory_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.inventory_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.inventory_service.infrastructure.model.warehouse.WarehouseFulfillmentCompletedEvent;
import org.awaitility.Awaitility;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class WarehouseFulfillmentCompletedEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, Envelope<?>> kafka;
    @Autowired
    private TestTopicsProperties topics;

    @Autowired
    private InventoryRepository inventoryRepo;
    @Autowired
    private ProductRepository productRepo;
    @Autowired
    private CategoryRepository categoryRepo;
    @Autowired
    private ProcessedEventRepository processedEventRepo;

    private static @NotNull WarehouseFulfillmentCompletedEvent getWarehouseFulfillmentCompletedEvent(String sku) {
        WarehouseFulfillmentCompletedEvent.LineItem lineItem =
                new WarehouseFulfillmentCompletedEvent.LineItem(
                        sku,
                        5,
                        5
                );

        WarehouseFulfillmentCompletedEvent.Section section =
                new WarehouseFulfillmentCompletedEvent.Section(
                        "section-1",
                        List.of(lineItem)
                );

        return new WarehouseFulfillmentCompletedEvent(
                "manifest-1",
                "store-1",
                LocalDate.now(),
                List.of(section)
        );
    }

    @Test
    void onWarehouseFulfillmentCompleted_success() {
        Category category = categoryRepo.save(
                new Category(
                        "cat",
                        "desc"
                )
        );
        Product product = productRepo.save(
                new Product(
                        "00010001",
                        "test",
                        "desc",
                        9.99,
                        category
                )
        );

        inventoryRepo.save(
                new InventoryItem(
                        product,
                        5,
                        "aisle 1",
                        Instant.now()
                )
        );

        Envelope<WarehouseFulfillmentCompletedEvent> envelope =
                TestEnvelopeFactory.warehouseFulfillmentCompleted(
                        "event-success",
                        getWarehouseFulfillmentCompletedEvent("00010001"),
                        1L
                );

        kafka.send(topics.warehouseFulfillmentCompleted(), "1", envelope);

        Awaitility.await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    InventoryItem updated =
                            inventoryRepo.findByProductSku("00010001")
                                    .orElseThrow();

                    assertThat(updated.getQuantity()).isEqualTo(10);
                });
    }

    @Test
    void onWarehouseFulfillmentCompleted_ignoresDuplicate() {
        Category category = categoryRepo.save(
                new Category(
                        "cat",
                        "desc"
                )
        );
        Product product = productRepo.save(
                new Product(
                        "00020002",
                        "test",
                        "desc",
                        19.99,
                        category
                )
        );

        inventoryRepo.save(
                new InventoryItem(
                        product,
                        10,
                        "aisle 1",
                        Instant.now()
                )
        );

        processedEventRepo.save(
                new ProcessedEvent(
                        "warehouse-duplicate-1",
                        EventType.WAREHOUSE_FULFILLMENT_COMPLETED.name(),
                        "FULFILLMENT:manifest-1"
                )
        );

        Envelope<WarehouseFulfillmentCompletedEvent> envelope =
                TestEnvelopeFactory.warehouseFulfillmentCompleted(
                        "warehouse-duplicate-1",
                        getWarehouseFulfillmentCompletedEvent("0002002"),
                        1L
                );

        kafka.send(topics.warehouseFulfillmentCompleted(), "1", envelope);

        Awaitility.await()
                .atMost(3, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    InventoryItem unchanged =
                            inventoryRepo.findByProductSku("00020002")
                                    .orElseThrow();

                    assertThat(unchanged.getQuantity()).isEqualTo(10);
                });
    }

    @Test
    void onWarehouseFulfillmentCompleted_ignoresStaleEvent() {
        Category category = categoryRepo.save(
                new Category(
                        "cat",
                        "desc"
                )
        );
        Product product = productRepo.save(
                new Product(
                        "00030003",
                        "test",
                        "desc",
                        29.99,
                        category
                )
        );

        inventoryRepo.save(
                new InventoryItem(
                        product,
                        5,
                        "aisle 1",
                        Instant.now()
                )
        );

        Envelope<WarehouseFulfillmentCompletedEvent> newer =
                TestEnvelopeFactory.warehouseFulfillmentCompleted(
                        "warehouse-stale-2",
                        getWarehouseFulfillmentCompletedEvent("00030003"),
                        2L
                );

        Envelope<WarehouseFulfillmentCompletedEvent> older =
                TestEnvelopeFactory.warehouseFulfillmentCompleted(
                        "warehouse-stale-1",
                        getWarehouseFulfillmentCompletedEvent("00030003"),
                        1L
                );

        kafka.send(topics.warehouseFulfillmentCompleted(), "1", newer);
        kafka.send(topics.warehouseFulfillmentCompleted(), "1", older);

        Awaitility.await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    InventoryItem updated =
                            inventoryRepo.findByProductSku("00030003")
                                    .orElseThrow();

                    assertThat(updated.getQuantity()).isEqualTo(10);
                });
    }
}
