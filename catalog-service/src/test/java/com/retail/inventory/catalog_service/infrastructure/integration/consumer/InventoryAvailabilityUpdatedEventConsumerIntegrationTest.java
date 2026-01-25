package com.retail.inventory.catalog_service.infrastructure.integration.consumer;

import com.retail.inventory.catalog_service.domain.model.catalog.CatalogItem;
import com.retail.inventory.catalog_service.domain.repository.CatalogRepository;
import com.retail.inventory.catalog_service.infrastructure.builder.TestEnvelopeFactory;
import com.retail.inventory.catalog_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.catalog_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.catalog_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.catalog_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.InventoryAvailabilityUpdatedEvent;
import com.retail.inventory.common.messaging.Envelope;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class InventoryAvailabilityUpdatedEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, Envelope<?>> kafka;
    @Autowired
    private TestTopicsProperties topics;

    @Autowired
    private CatalogRepository catalogRepo;
    @Autowired
    private ProcessedEventRepository processedRepo;

    private void setupItem(
            String sku
    ) {
        CatalogItem item = catalogRepo.findByProductSku(sku)
                .orElse(
                        new CatalogItem(
                                sku,
                                "item",
                                "desc",
                                "aisle 1",
                                9.99,
                                5,
                                6,
                                "",
                                List.of()
                        )
                );

        catalogRepo.save(item);
    }

    @Test
    void onInventoryAvailabilityUpdated_newProduct_success() {
        setupItem(
                "00010001-ava"
        );

        Envelope<InventoryAvailabilityUpdatedEvent> envelope =
                TestEnvelopeFactory.inventoryAvailabilityUpdated(
                        "availability-successful-1",
                        "00010001-ava",
                        3,
                        7,
                        1L
                );

        kafka.send(topics.inventoryAvailabilityUpdated(), "1", envelope);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    CatalogItem item = catalogRepo.findByProductSku("00010001-ava")
                            .orElse(null);
                    assertThat(item).isNotNull();

                    assertThat(item.getAvailableQuantity()).isEqualTo(3);
                    assertThat(item.getReservedQuantity()).isEqualTo(7);
                });
    }

    @Test
    void onInventoryAvailabilityUpdated_existingProduct_ignored() {
        Envelope<InventoryAvailabilityUpdatedEvent> envelope =
                TestEnvelopeFactory.inventoryAvailabilityUpdated(
                        "availability-ignored-1",
                        "00020002-ava",
                        3,
                        7,
                        1L
                );

        kafka.send(topics.inventoryAvailabilityUpdated(), "2", envelope);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    assertThat(processedRepo.count()).isGreaterThan(0);
                    assertThat(processedRepo.existsById("availability-ignored-1")).isTrue();

                    CatalogItem item = catalogRepo.findByProductSku("00020002-ava")
                            .orElse(null);
                    assertThat(item).isNull();
                });
    }

    @Test
    void onInventoryAvailabilityUpdated_ignoresDuplicateEvent() {
        setupItem(
                "00030003-ava"
        );

        Envelope<InventoryAvailabilityUpdatedEvent> envelope =
                TestEnvelopeFactory.inventoryAvailabilityUpdated(
                        "availability-duplicate-1",
                        "00030003-ava",
                        3,
                        7,
                        1L
                );

        kafka.send(topics.inventoryAvailabilityUpdated(), "3", envelope);
        kafka.send(topics.inventoryAvailabilityUpdated(), "3", envelope);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    assertThat(processedRepo.existsById(envelope.getEventId())).isTrue();
                    assertThat(processedRepo.findByAggregateKey("AVAILABILITY_UPDATED:00030003-ava").size()).isEqualTo(1);
                });
    }

    @Test
    void onInventoryAvailabilityUpdated_ignoresStaleEvent() {
        setupItem(
                "00040004-ava"
        );

        Envelope<InventoryAvailabilityUpdatedEvent> older =
                TestEnvelopeFactory.inventoryAvailabilityUpdated(
                        "availability-stale-1",
                        "00040004-ava",
                        3,
                        7,
                        1L
                );
        Envelope<InventoryAvailabilityUpdatedEvent> newer =
                TestEnvelopeFactory.inventoryAvailabilityUpdated(
                        "availability-stale-2",
                        "00040004-ava",
                        1,
                        9,
                        2L
                );

        kafka.send(topics.inventoryAvailabilityUpdated(), "4", newer);
        kafka.send(topics.inventoryAvailabilityUpdated(), "4", older);

        Awaitility
                .await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    assertThat(processedRepo.existsById(newer.getEventId())).isTrue();
                    assertThat(processedRepo.existsById(older.getEventId())).isTrue();

                    CatalogItem item = catalogRepo.findByProductSku("00040004-ava")
                            .orElse(null);
                    assertThat(item).isNotNull();
                    assertThat(item.getAvailableQuantity()).isEqualTo(1);
                    assertThat(item.getReservedQuantity()).isEqualTo(9);
                });
    }
}
