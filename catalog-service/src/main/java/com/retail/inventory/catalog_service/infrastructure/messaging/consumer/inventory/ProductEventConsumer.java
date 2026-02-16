package com.retail.inventory.catalog_service.infrastructure.messaging.consumer.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.catalog_service.application.service.CatalogService;
import com.retail.inventory.catalog_service.domain.repository.CatalogRepository;
import com.retail.inventory.catalog_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.catalog_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.catalog_service.infrastructure.messaging.consumer.EventConsumer;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.ProductSnapshot;
import com.retail.inventory.common.messaging.Envelope;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class ProductEventConsumer extends EventConsumer {
    private final CatalogService catalogService;
    private final CatalogRepository catalogRepo;

    private final ObjectMapper mapper;

    public ProductEventConsumer(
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
            topics = "${spring.kafka.topics.productSnapshots}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onProductSnapshotReceived(ConsumerRecord<String, Envelope<ProductSnapshot>> record) {
        Envelope<ProductSnapshot> envelope = record.value();
        ProductSnapshot event = mapper.convertValue(envelope.getPayload(), ProductSnapshot.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate ProductSnapshot for sku={}, event id={}", event.sku(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale ProductSnapshot for sku={}, event id={}", event.sku(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        catalogRepo.findByProductSku(event.sku())
                .ifPresentOrElse(
                        item -> catalogService.applyProductSnapshotToItem(item, event),
                        () -> catalogService.initializeItem(event)
                );

        saveEvent(envelope);
    }
}
