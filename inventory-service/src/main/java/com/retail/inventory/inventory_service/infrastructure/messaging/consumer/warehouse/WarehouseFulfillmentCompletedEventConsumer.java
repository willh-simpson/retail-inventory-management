package com.retail.inventory.inventory_service.infrastructure.messaging.consumer.warehouse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.inventory_service.application.service.InventoryService;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.consumer.EventConsumer;
import com.retail.inventory.inventory_service.infrastructure.model.warehouse.WarehouseFulfillmentCompletedEvent;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class WarehouseFulfillmentCompletedEventConsumer extends EventConsumer {
    private final InventoryService inventoryService;
    private final ObjectMapper mapper;

    public WarehouseFulfillmentCompletedEventConsumer(
            EventVersionRepository evRepo,
            ProcessedEventRepository processedRepo,
            InventoryService inventoryService,
            ObjectMapper mapper
    ) {
        super(evRepo, processedRepo);

        this.inventoryService = inventoryService;
        this.mapper = mapper;
    }

    @Transactional
    @KafkaListener(
            id = "warehouseFulfillmentCompletedListener",
            topics = "${spring.kafka.topics.warehouseFulfillmentCompleted}"
    )
    public void onWarehouseFulfillmentCompleted(ConsumerRecord<String, Envelope<WarehouseFulfillmentCompletedEvent>> record) {
        Envelope<WarehouseFulfillmentCompletedEvent> envelope = record.value();
        WarehouseFulfillmentCompletedEvent event = mapper.convertValue(envelope.getPayload(), WarehouseFulfillmentCompletedEvent.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate WarehouseFulfillmentCompletedEvent for manifest id={}, event id={}", event.fulfillmentManifestId(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale WarehouseFulfillmentCompletedEvent for manifest id={}, event id={}", event.fulfillmentManifestId(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        for (WarehouseFulfillmentCompletedEvent.Section section : event.sections()) {
            for (WarehouseFulfillmentCompletedEvent.LineItem item : section.items()) {
                inventoryService.replenishInventoryFromWarehouse(item.sku(), item.fulfilledQuantity());
            }
        }

        saveEvent(envelope);
    }
}
