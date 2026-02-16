package com.retail.inventory.catalog_service.infrastructure.messaging.consumer.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.catalog_service.application.service.CatalogService;
import com.retail.inventory.catalog_service.domain.repository.CatalogRepository;
import com.retail.inventory.catalog_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.catalog_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.catalog_service.infrastructure.messaging.consumer.EventConsumer;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.InventorySnapshot;
import com.retail.inventory.common.messaging.Envelope;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class InventoryEventConsumer extends EventConsumer {
    private final CatalogService catalogService;
    private final CatalogRepository catalogRepo;
    private final ObjectMapper mapper;

    public InventoryEventConsumer(
        EventVersionRepository evRepo,
        ProcessedEventRepository processedRepo,
        CatalogService catalogService,
        CatalogRepository catalogRepo,
        ObjectMapper mapper
    ) {
        super(evRepo, processedRepo);

        this.catalogService = catalogService;
        this.catalogRepo = catalogRepo;
        this.mapper = mapper;
    }

    @Transactional
    @KafkaListener(
            topics = "${spring.kafka.topics.inventorySnapshots}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onInventorySnapshotReceived(ConsumerRecord<String, Envelope<InventorySnapshot>> record) {
        Envelope<InventorySnapshot> envelope = record.value();
        InventorySnapshot event = mapper.convertValue(envelope.getPayload(), InventorySnapshot.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate InventorySnapshot for sku={}, event id={}", event.productSku(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale InventorySnapshot for sku={}, event id={}", event.productSku(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        catalogRepo.findByProductSku(event.productSku())
                        .ifPresentOrElse(
                                item -> catalogService.applyInventorySnapshotToItem(item, event),
                                () -> catalogService.initializeItem(event)
                        );

        saveEvent(envelope);
    }
}
