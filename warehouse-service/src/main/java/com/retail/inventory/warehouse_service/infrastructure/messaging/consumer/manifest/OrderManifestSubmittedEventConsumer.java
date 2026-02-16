package com.retail.inventory.warehouse_service.infrastructure.messaging.consumer.manifest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.warehouse_service.application.service.fulfillment.WarehouseFulfillmentService;
import com.retail.inventory.warehouse_service.application.service.manifest.OrderManifestService;
import com.retail.inventory.warehouse_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.warehouse_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.warehouse_service.infrastructure.messaging.consumer.EventConsumer;
import com.retail.inventory.warehouse_service.infrastructure.model.manifest.OrderManifestSubmittedEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class OrderManifestSubmittedEventConsumer extends EventConsumer {
    private final WarehouseFulfillmentService warehouseFulfillmentService;
    private final ObjectMapper mapper;

    public OrderManifestSubmittedEventConsumer(
            EventVersionRepository evRepo,
            ProcessedEventRepository processedRepo,
            OrderManifestService orderManifestService,
            WarehouseFulfillmentService warehouseFulfillmentService,
            ObjectMapper mapper
    ) {
        super(evRepo, processedRepo);
        this.warehouseFulfillmentService = warehouseFulfillmentService;
        this.mapper = mapper;
    }

    @Transactional
    @KafkaListener(
            topics = "${spring.kafka.topics.orderManifestSubmitted}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onOrderManifestSubmitted(ConsumerRecord<String, Envelope<OrderManifestSubmittedEvent>> record) {
        Envelope<OrderManifestSubmittedEvent> envelope = record.value();
        OrderManifestSubmittedEvent event = mapper.convertValue(envelope.getPayload(), OrderManifestSubmittedEvent.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate OrderManifestSubmittedEvent for manifest={}, event id={}", event.orderManifestId(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale OrderManifestSubmittedEvent for manifest={}, event id={}", event.orderManifestId(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        warehouseFulfillmentService.fulfillOrder(event.orderManifestId()); // TODO: this functionality needs to be updated to execute once per day.

        saveEvent(envelope);
    }
}
