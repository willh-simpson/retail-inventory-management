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
import com.retail.inventory.catalog_service.infrastructure.model.inventory.ProductSnapshot;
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
public class ProductEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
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
        Category parent = categoryRepo.findById("category-parent-pro")
                .orElse(
                        new Category(
                                "category-parent-pro",
                                "parent",
                                "desc",
                                null
                        )
                );
        parent.reparent(null);
        categoryRepo.save(parent);

        Category category = categoryRepo.findById("category-2-pro")
                .orElse(
                        new Category(
                                "category-2-pro",
                                "category 2",
                                "desc",
                                "category-parent-pro"
                        )
                );
        category.reparent(parent);
        categoryRepo.save(category);
    }

    @Test
    void onProductSnapshotReceived_newProduct_newCategory_success() throws Exception {
        Envelope<ProductSnapshot> envelope =
                TestEnvelopeFactory.productSnapshot(
                        "product-successful-1",
                        EventType.PRODUCT_CREATED,
                        "00010001-pro",
                        9.99,
                        "category-1-pro",
                        1L
                );

        kafka.send(topics.productSnapshots(), "1", envelope);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    CatalogItem item = catalogRepo.findByProductSku("00010001-pro")
                            .orElse(null);
                    assertThat(item).isNotNull();

                    assertThat(item.getStatus().getStatus()).isEqualTo(ActiveStatus.INACTIVE);
                    assertThat(item.getCategoryId()).isEqualTo("category-1-pro");
                    assertThat(item.getCategoryPath()).containsExactly(
                            Category.UNCONFIGURED_CATEGORIES_PARENT, "category-1-pro"
                    );
                    assertThat(item.getPrice()).isEqualTo(9.99);
                    assertThat(item.getAvailableQuantity()).isEqualTo(CatalogItem.UNINITIALIZED_QUANTITY);
                    assertThat(item.getReservedQuantity()).isEqualTo(CatalogItem.UNINITIALIZED_QUANTITY);

                    assertThat(processedRepo.count()).isGreaterThan(0);
                    assertThat(processedRepo.existsById("product-successful-1")).isTrue();
                    ProcessedEvent processedEvent = processedRepo.findById("product-successful-1")
                                    .orElseThrow();

                    assertThat(processedEvent.getEventType()).isEqualTo("PRODUCT_CREATED");
                    assertThat(processedEvent.getAggregateKey()).isEqualTo("PRODUCT:00010001-pro");
                });
    }

    @Test
    void onProductSnapshotReceived_existingProduct_success() throws Exception {
        setupCategories();

        CatalogItem existingItem = new CatalogItem(
                "00020002-pro",
                "product 2",
                "desc",
                "aisle 1",
                19.99,
                4,
                5,
                "category-2-pro",
                List.of(
                        "category-parent-pro", "category-2-pro"
                )
        );
        catalogRepo.save(existingItem);

        Envelope<ProductSnapshot> envelope =
                TestEnvelopeFactory.productSnapshot(
                        "product-successful-2",
                        EventType.PRODUCT_UPDATED,
                        "00020002-pro",
                        29.99,
                        "category-2-pro",
                        1L
                );

        kafka.send(topics.productSnapshots(), "2", envelope);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    CatalogItem item = catalogRepo.findByProductSku("00020002-pro")
                            .orElse(null);
                    assertThat(item).isNotNull();

                    assertThat(item.getStatus().getStatus()).isEqualTo(ActiveStatus.INACTIVE);
                    assertThat(item.getCategoryId()).isEqualTo("category-2-pro");
                    assertThat(item.getCategoryPath()).containsExactly(
                            "category-parent-pro", "category-2-pro"
                    );
                    assertThat(item.getPrice()).isEqualTo(29.99);
                    assertThat(item.getAvailableQuantity()).isEqualTo(4);
                    assertThat(item.getReservedQuantity()).isEqualTo(5);

                    assertThat(processedRepo.count()).isGreaterThan(0);
                    assertThat(processedRepo.existsById("product-successful-2")).isTrue();
                    ProcessedEvent processedEvent = processedRepo.findById("product-successful-2")
                                    .orElseThrow();

                    assertThat(processedEvent.getEventType()).isEqualTo("PRODUCT_UPDATED");
                    assertThat(processedEvent.getAggregateKey()).isEqualTo("PRODUCT:00020002-pro");
                });
    }

    @Test
    void onProductSnapshotReceived_ignoresDuplicateEvent() {
        setupCategories();

        CatalogItem existingItem = new CatalogItem(
                "00030003-pro",
                "product 3",
                "desc",
                "aisle 1",
                19.99,
                4,
                5,
                "category-2-pro",
                List.of(
                        "category-parent-pro", "category-2-pro"
                )
        );
        catalogRepo.save(existingItem);

        Envelope<ProductSnapshot> envelope =
                TestEnvelopeFactory.productSnapshot(
                        "product-duplicate-1",
                        EventType.PRODUCT_UPDATED,
                        "00030003-pro",
                        29.99,
                        "category-2-pro",
                        1L
                );

        kafka.send(topics.productSnapshots(), "3", envelope);
        kafka.send(topics.productSnapshots(), "3", envelope);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    assertThat(processedRepo.existsById(envelope.getEventId())).isTrue();
                    assertThat(processedRepo.findByAggregateKey("PRODUCT:00030003-pro").size()).isEqualTo(1);
                });
    }

    @Test
    void onProductSnapshotReceived_ignoresStaleEvent() {
        setupCategories();

        CatalogItem existingItem = new CatalogItem(
                "00040004-pro",
                "product 4",
                "desc",
                "aisle 1",
                19.99,
                4,
                5,
                "category-2-pro",
                List.of(
                        "category-parent-pro", "category-2-pro"
                )
        );
        catalogRepo.save(existingItem);

        Envelope<ProductSnapshot> older =
                TestEnvelopeFactory.productSnapshot(
                        "product-stale-1",
                        EventType.PRODUCT_UPDATED,
                        "00040004-pro",
                        29.99,
                        "category-2-pro",
                        1L
                );
        Envelope<ProductSnapshot> newer =
                TestEnvelopeFactory.productSnapshot(
                        "product-stale-2",
                        EventType.PRODUCT_UPDATED,
                        "00040004-pro",
                        39.99,
                        "category-2-pro",
                        2L
                );

        kafka.send(topics.productSnapshots(), "4", newer);
        kafka.send(topics.productSnapshots(), "4", older);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    assertThat(processedRepo.existsById(newer.getEventId())).isTrue();
                    assertThat(processedRepo.existsById(older.getEventId())).isTrue();

                    CatalogItem item = catalogRepo.findByProductSku("00040004-pro")
                            .orElse(null);
                    assertThat(item).isNotNull();
                    assertThat(item.getPrice()).isEqualTo(39.99);
                });
    }
}
