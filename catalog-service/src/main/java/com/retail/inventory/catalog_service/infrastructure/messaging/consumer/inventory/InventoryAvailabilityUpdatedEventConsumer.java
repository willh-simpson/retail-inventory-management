package com.retail.inventory.catalog_service.infrastructure.messaging.consumer.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.catalog_service.domain.repository.CatalogRepository;
import com.retail.inventory.catalog_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.catalog_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.catalog_service.infrastructure.messaging.consumer.EventConsumer;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.InventoryAvailabilityUpdatedEvent;
import com.retail.inventory.common.messaging.Envelope;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class InventoryAvailabilityUpdatedEventConsumer extends EventConsumer {
    private final CatalogRepository catalogRepo;
    private final ObjectMapper mapper;

    public InventoryAvailabilityUpdatedEventConsumer(
            EventVersionRepository evRepo,
            ProcessedEventRepository processedRepo,
            CatalogRepository catalogRepo,
            ObjectMapper mapper
    ) {
        super(evRepo, processedRepo);

        this.catalogRepo = catalogRepo;
        this.mapper = mapper;
    }

    @Transactional
    @KafkaListener(
            topics = "${spring.kafka.topics.inventoryAvailabilityUpdated}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onInventoryAvailabilityUpdated(ConsumerRecord<String, Envelope<InventoryAvailabilityUpdatedEvent>> record) {
        Envelope<InventoryAvailabilityUpdatedEvent> envelope = record.value();
        InventoryAvailabilityUpdatedEvent event = mapper.convertValue(envelope.getPayload(), InventoryAvailabilityUpdatedEvent.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate InventoryAvailabilityUpdatedEvent for sku={}, event id={}", event.productSku(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale InventoryAvailabilityUpdatedEvent for sku={}, event id={}", event.productSku(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        // if a product doesn't exist in the repo then it can be ignored
        catalogRepo.findByProductSku(event.productSku())
                .ifPresent(
                        item -> {
                            item.setAvailableQuantity(event.availableQuantity());
                            item.setReservedQuantity(event.reservedQuantity());

                            item.reconcileAfterInventoryEvent();
                            item.updateProjectionIfNeeded();

                            catalogRepo.save(item);
                        }
                );

        saveEvent(envelope);
    }
}
