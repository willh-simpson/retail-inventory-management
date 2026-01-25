package com.retail.inventory.order_service.infrastructure.messaging.consumer.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.order_service.api.dto.inventory.InventorySnapshotDto;
import com.retail.inventory.order_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.InventorySnapshotRepository;
import com.retail.inventory.order_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.EventConsumer;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class InventoryEventConsumer extends EventConsumer {
    private final InventorySnapshotRepository snapshotRepo;
    private final MeterRegistry meterRegistry;
    private final ObjectMapper mapper;

    public InventoryEventConsumer(
            EventVersionRepository evRepo,
            InventorySnapshotRepository snapshotRepo,
            ProcessedEventRepository processedRepo,
            MeterRegistry meterRegistry,
            ObjectMapper mapper
    ) {
        super(evRepo, processedRepo);

        this.snapshotRepo = snapshotRepo;
        this.meterRegistry = meterRegistry;
        this.mapper = mapper;
    }

    @Transactional
    @KafkaListener(
            topics = "${spring.kafka.topics.inventorySnapshots}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onInventorySnapshotReceived(ConsumerRecord<String, Envelope<InventorySnapshotDto>> record) {
        Envelope<InventorySnapshotDto> envelope = record.value();
        InventorySnapshotDto event = mapper.convertValue(envelope.getPayload(), InventorySnapshotDto.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring stale InventorySnapshotDto for sku={}, event id={}", event.productSku(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale InventorySnapshotDto for sku={}, event id={}", event.productSku(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        snapshotRepo.save(InventorySnapshotDto.toEntity(event, envelope.getVersion()));

        saveEvent(envelope);

        // TODO: other consumers should be refactored in order to integrate with meter registry. keeping this code here as reference for later
//        try {
//            Envelope<InventorySnapshotDto> envelope = record.value();
//            InventorySnapshotDto payload = mapper.convertValue(envelope.getPayload(), InventorySnapshotDto.class);
//
//
//            // check if item has already been processed
//            if (processedRepo.existsById(envelope.getEventId())) {
//                return; // duplicate event: ignore
//            }
//
//            // check version
//            InventorySnapshot existing = snapshotRepo
//                    .findByProductSku(payload.productSku())
//                    .orElse(null);
//
//            if (existing == null || envelope.getVersion() > existing.getVersion()) {
//                snapshotRepo.save(InventorySnapshotDto.toEntity(payload, envelope.getVersion()));
//                meterRegistry.counter("inventory.events.consumed").increment();
//            } else {
//                meterRegistry.counter("inventory.events.ignored_stale").increment();
//            }
//
//            // mark event as processed
//            processedRepo.save(
//                    new ProcessedEvent(
//                            envelope.getEventId(),
//                            envelope.getEventType().name(),
//                            envelope.getAggregateKey()
//                    )
//            );
//        } catch (Exception e) {
//            meterRegistry.counter("inventory.events.failed").increment();
//        }
    }
}
