package com.retail.inventory.warehouse_service.infrastructure.integration.consumer;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.warehouse_service.domain.model.manifest.OrderManifest;
import com.retail.inventory.warehouse_service.domain.model.fulfillment.WarehouseFulfillmentSnapshot;
import com.retail.inventory.warehouse_service.domain.repository.fulfillment.WarehouseFulfillmentSnapshotRepository;
import com.retail.inventory.warehouse_service.domain.repository.manifest.OrderManifestRepository;
import com.retail.inventory.warehouse_service.infrastructure.builder.TestEnvelopeFactory;
import com.retail.inventory.warehouse_service.infrastructure.config.TestTopicConfig;
import com.retail.inventory.warehouse_service.infrastructure.config.TestTopicsProperties;
import com.retail.inventory.warehouse_service.infrastructure.event.model.ProcessedEvent;
import com.retail.inventory.warehouse_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.warehouse_service.infrastructure.integration.AbstractKafkaIntegrationTest;
import com.retail.inventory.warehouse_service.infrastructure.model.manifest.OrderManifestSubmittedEvent;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestTopicConfig.class)
public class OrderManifestSubmittedEventConsumerIntegrationTest extends AbstractKafkaIntegrationTest {
    @Autowired
    private KafkaTemplate<String, Envelope<?>> kafka;

    @Autowired
    private TestTopicsProperties topics;

    @Autowired
    private OrderManifestRepository manifestRepository;
    @Autowired
    private WarehouseFulfillmentSnapshotRepository snapshotRepo;

    @Autowired
    private ProcessedEventRepository processedRepo;

    @Test
    void onManifestSubmitted_success() {
        OrderManifest manifest = manifestRepository.save(
                new OrderManifest(
                        "store-1",
                        LocalDate.now(),
                        List.of()
                )
        );

        Envelope<OrderManifestSubmittedEvent> envelope =
                TestEnvelopeFactory.orderManifestSubmitted(
                        "manifest-submitted-1",
                        manifest.getId(),
                        "store-1",
                        LocalDate.now(),
                        1L
                );

        kafka.send(topics.orderManifestSubmitted(), "1", envelope);

        Awaitility.await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() ->
                        assertThat(snapshotRepo.findAll()).hasSize(1)
                );

        WarehouseFulfillmentSnapshot snapshot =
                snapshotRepo.findAll().get(0);

        assertThat(snapshot.getStoreId()).isEqualTo("store-1");
        assertThat(snapshot.getStatus())
                .isEqualTo(WarehouseFulfillmentSnapshot.Status.CREATED);
    }

    @Test
    void onManifestSubmitted_ignoresDuplicate() {
        processedRepo.save(
                new ProcessedEvent(
                        "duplicate-id",
                        EventType.WAREHOUSE_ORDER_MANIFEST_SUBMITTED.name(),
                        "ORDER_MANIFEST:store-1-2026-02-16"
                )
        );

        Envelope<OrderManifestSubmittedEvent> envelope =
                TestEnvelopeFactory.orderManifestSubmitted(
                        "manifest-submitted-1",
                        "manifest-1",
                        "store-1",
                        LocalDate.now(),
                        1L
                );

        kafka.send(topics.orderManifestSubmitted(), "1", envelope);

        Awaitility.await()
                .atMost(3, TimeUnit.SECONDS)
                .untilAsserted(() ->
                        assertThat(snapshotRepo.findAll()).isEmpty()
                );
    }

    @Test
    void onManifestSubmitted_ignoresStaleEvent() {
        OrderManifest manifest = manifestRepository.save(
                new OrderManifest(
                        "store-1",
                        LocalDate.now(),
                        List.of()
                )
        );

        Envelope<OrderManifestSubmittedEvent> newer =
                TestEnvelopeFactory.orderManifestSubmitted(
                        "manifest-stale-2",
                        manifest.getId(),
                        "store-1",
                        LocalDate.now(),
                        2L
                );

        Envelope<OrderManifestSubmittedEvent> older =
                TestEnvelopeFactory.orderManifestSubmitted(
                        "manifest-stale-1",
                        manifest.getId(),
                        "store-1",
                        LocalDate.now(),
                        1L
                );

        kafka.send(topics.orderManifestSubmitted(), "1", newer);
        kafka.send(topics.orderManifestSubmitted(), "1", older);

        Awaitility.await()
                .atMost(5, TimeUnit.SECONDS)
                .untilAsserted(() ->
                        assertThat(snapshotRepo.findAll()).hasSize(1)
                );
    }
}
