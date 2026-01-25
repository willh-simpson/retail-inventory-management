package com.retail.inventory.order_service.infrastructure.messaging.consumer.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.order_service.api.dto.inventory.ProductSnapshotDto;
import com.retail.inventory.order_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.order_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.ProductSnapshotRepository;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.EventConsumer;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class ProductEventConsumer extends EventConsumer {
    private final ProductSnapshotRepository snapshotRepo;
    private final MeterRegistry meterRegistry;
    private final ObjectMapper mapper;

    public ProductEventConsumer(
            EventVersionRepository evRepo,
            ProductSnapshotRepository snapshotRepo,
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
            topics = "${spring.kafka.topics.productSnapshots}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(ConsumerRecord<String, Envelope<ProductSnapshotDto>> record) {
        Envelope<ProductSnapshotDto> envelope = record.value();
        ProductSnapshotDto event = mapper.convertValue(envelope.getPayload(), ProductSnapshotDto.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate ProductSnapshotDto for sku={}, event id={}", event.sku(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale ProductSnapshotDto for sku={}, event id={}", event.sku(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        snapshotRepo.save(ProductSnapshotDto.toEntity(event, envelope.getVersion()));

        saveEvent(envelope);

        // TODO: hold this implementation for adding observability for other consumers later
//        try {
//            Envelope<ProductSnapshotDto> envelope = record.value();
//            ProductSnapshotDto payload = mapper.convertValue(envelope.getPayload(), ProductSnapshotDto.class);
//
//            // check if event is already processed
//            if (eventRepo.existsById(envelope.getEventId())) {
//                meterRegistry.counter("products.events.duplicate").increment();
//                return;
//            }
//
//            // check version
//            ProductSnapshot existing = snapshotRepo
//                    .findBySku(payload.sku())
//                    .orElse(null);
//
//            if (existing == null || envelope.getVersion() > existing.getVersion()) {
//                snapshotRepo.save(ProductSnapshotDto.toEntity(payload, envelope.getVersion()));
//                meterRegistry.counter("products.events.consumed").increment();
//            } else {
//                meterRegistry.counter("products.events.ignored_stale").increment();
//            }
//        } catch (Exception e) {
//            meterRegistry.counter("products.events.failed").increment();
//        }
    }
}
