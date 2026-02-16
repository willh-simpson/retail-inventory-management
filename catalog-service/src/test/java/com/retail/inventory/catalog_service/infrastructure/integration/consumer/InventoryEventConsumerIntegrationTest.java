package com.retail.inventory.catalog_service.infrastructure.integration.consumer;

import com.retail.inventory.catalog_service.application.service.CatalogService;
import com.retail.inventory.catalog_service.application.service.CategoryService;
import com.retail.inventory.catalog_service.domain.model.catalog.CatalogItem;
import com.retail.inventory.catalog_service.domain.model.catalog.Category;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.ActiveStatus;
import com.retail.inventory.catalog_service.domain.repository.CatalogRepository;
import com.retail.inventory.catalog_service.domain.repository.CategoryRepository;
import com.retail.inventory.catalog_service.infrastructure.builder.TestEnvelopeFactory;
import com.retail.inventory.catalog_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.catalog_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.catalog_service.infrastructure.event.model.ProcessedEvent;
import com.retail.inventory.catalog_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.catalog_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.InventorySnapshot;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class InventoryEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, Envelope<?>> kafka;
    @Autowired
    private TestTopicsProperties topics;

    @Autowired
    private CatalogService catalogService;
    @Autowired
    private CategoryService categoryService;
    @Autowired
    private CatalogRepository catalogRepo;
    @Autowired
    private CategoryRepository categoryRepo;
    @Autowired
    private ProcessedEventRepository processedRepo;

    private void setupCategories() {
        Category parent = categoryRepo.findById("category-parent-inv")
                .orElse(
                        new Category(
                                "category-parent-inv",
                                "parent",
                                "desc",
                                null
                        )
                );
        parent.reparent(null);
        categoryRepo.save(parent);

        Category category = categoryRepo.findById("category-1-inv")
                .orElse(
                        new Category(
                                "category-1-inv",
                                "category 1",
                                "desc",
                                "category-parent-inv"
                        )
                );
        category.reparent(parent);
        categoryRepo.save(category);
    }

    @Test
    void onInventorySnapshotReceived_newProduct_success() throws Exception {
        Envelope<InventorySnapshot> envelope =
                TestEnvelopeFactory.inventorySnapshot(
                        "inventory-successful-1",
                        EventType.INVENTORY_CREATED,
                        "00010001-inv",
                        5,
                        6,
                        "aisle 1",
                        1L
                );

        kafka.send(topics.inventorySnapshots(), "1", envelope);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    CatalogItem item = catalogRepo.findByProductSku("00010001-inv")
                            .orElse(null);
                    assertThat(item).isNotNull();

                    assertThat(item.getStatus().getStatus()).isEqualTo(ActiveStatus.INACTIVE);
                    assertThat(item.getAvailableQuantity()).isEqualTo(5);
                    assertThat(item.getReservedQuantity()).isEqualTo(6);
                    assertThat(item.getLocation()).isEqualTo("aisle 1");
                    assertThat(item.getPrice()).isEqualTo(CatalogItem.UNINITIALIZED_PRICE);
                    assertThat(item.getCategoryId()).isBlank();
                    assertThat(item.getCategoryPath()).isEmpty();

                    assertThat(processedRepo.count()).isGreaterThan(0);
                    assertThat(processedRepo.existsById("inventory-successful-1")).isTrue();
                    ProcessedEvent processedEvent = processedRepo.findById("inventory-successful-1")
                            .orElseThrow();

                    assertThat(processedEvent.getEventType()).isEqualTo("INVENTORY_CREATED");
                    assertThat(processedEvent.getAggregateKey()).isEqualTo("INVENTORY:00010001-inv");
                });
    }

    @Test
    void onInventorySnapshotReceived_existingProduct_success() throws Exception {
        setupCategories();

        CatalogItem existingItem = new CatalogItem(
                "00020002-inv",
                "product 2",
                "desc",
                "aisle 1",
                19.99,
                4,
                5,
                "category-1-inv",
                List.of(
                        "category-parent-inv", "category-1-inv"
                )
        );
        catalogRepo.save(existingItem);

        Envelope<InventorySnapshot> envelope =
                TestEnvelopeFactory.inventorySnapshot(
                        "inventory-successful-2",
                        EventType.INVENTORY_UPDATED,
                        "00020002-inv",
                        3,
                        6,
                        "aisle 2",
                        1L
                );

        kafka.send(topics.inventorySnapshots(), "2", envelope);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    CatalogItem item = catalogRepo.findByProductSku("00020002-inv")
                            .orElse(null);
                    assertThat(item).isNotNull();

                    assertThat(item.getLocation()).isEqualTo("aisle 2");
                    assertThat(item.getAvailableQuantity()).isEqualTo(3);
                    assertThat(item.getReservedQuantity()).isEqualTo(6);

                    assertThat(processedRepo.count()).isGreaterThan(0);
                    assertThat(processedRepo.existsById("inventory-successful-2")).isTrue();
                    ProcessedEvent processedEvent = processedRepo.findById("inventory-successful-2")
                            .orElseThrow();

                    assertThat(processedEvent.getEventType()).isEqualTo("INVENTORY_UPDATED");
                    assertThat(processedEvent.getAggregateKey()).isEqualTo("INVENTORY:00020002-inv");
                });
    }

    @Test
    void onInventorySnapshotReceived_ignoresDuplicateEvent() {
        setupCategories();

        CatalogItem existingItem = new CatalogItem(
                "00030003-inv",
                "product 3",
                "desc",
                "aisle 1",
                19.99,
                4,
                5,
                "category-1-inv",
                List.of(
                        "category-parent-inv", "category-1-inv"
                )
        );
        catalogRepo.save(existingItem);

        Envelope<InventorySnapshot> envelope =
                TestEnvelopeFactory.inventorySnapshot(
                        "inventory-duplicate-1",
                        EventType.INVENTORY_UPDATED,
                        "00030003-inv",
                        3,
                        6,
                        "aisle 2",
                        1L
                );

        kafka.send(topics.inventorySnapshots(), "3", envelope);
        kafka.send(topics.inventorySnapshots(), "3", envelope);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    assertThat(processedRepo.existsById(envelope.getEventId())).isTrue();
                    assertThat(processedRepo.findByAggregateKey("INVENTORY:00030003-inv").size()).isEqualTo(1);
                });
    }

    @Test
    void onInventorySnapshotReceived_ignoresStaleEvent() {
        setupCategories();

        CatalogItem existingItem = new CatalogItem(
                "00040004-inv",
                "product 4",
                "desc",
                "aisle 1",
                19.99,
                4,
                5,
                "category-1-inv",
                List.of(
                        "category-parent-inv", "category-1-inv"
                )
        );
        catalogRepo.save(existingItem);

        Envelope<InventorySnapshot> older =
                TestEnvelopeFactory.inventorySnapshot(
                        "inventory-stale-1",
                        EventType.INVENTORY_UPDATED,
                        "00040004-inv",
                        3,
                        6,
                        "aisle 2",
                        1L
                );
        Envelope<InventorySnapshot> newer =
                TestEnvelopeFactory.inventorySnapshot(
                        "inventory-stale-2",
                        EventType.INVENTORY_UPDATED,
                        "00040004-inv",
                        2,
                        7,
                        "aisle 3",
                        2L
                );

        kafka.send(topics.inventorySnapshots(), "4", newer);
        kafka.send(topics.inventorySnapshots(), "4", older);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    assertThat(processedRepo.existsById(newer.getEventId())).isTrue();
                    assertThat(processedRepo.existsById(older.getEventId())).isTrue();

                    CatalogItem item = catalogRepo.findByProductSku("00040004-inv")
                            .orElse(null);
                    assertThat(item).isNotNull();

                    assertThat(item.getAvailableQuantity()).isEqualTo(2);
                    assertThat(item.getReservedQuantity()).isEqualTo(7);
                    assertThat(item.getLocation()).isEqualTo("aisle 3");
                });
    }
}
