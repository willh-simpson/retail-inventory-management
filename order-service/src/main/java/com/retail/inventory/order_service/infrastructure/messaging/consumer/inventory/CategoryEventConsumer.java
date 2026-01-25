package com.retail.inventory.order_service.infrastructure.messaging.consumer.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.order_service.api.dto.inventory.CategorySnapshotDto;
import com.retail.inventory.order_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.order_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.CategorySnapshotRepository;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.EventConsumer;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class CategoryEventConsumer extends EventConsumer {
    private final CategorySnapshotRepository snapshotRepo;
    private final MeterRegistry meterRegistry;
    private final ObjectMapper mapper;

    public CategoryEventConsumer(
            EventVersionRepository evRepo,
            CategorySnapshotRepository snapshotRepo,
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
            topics = "${spring.kafka.topics.categorySnapshots}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onCategorySnapshotReceived(ConsumerRecord<String, Envelope<CategorySnapshotDto>> record) {
        Envelope<CategorySnapshotDto> envelope = record.value();
        CategorySnapshotDto event = mapper.convertValue(envelope.getPayload(), CategorySnapshotDto.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate CategorySnapshotDto for name={}, event id={}", event.name(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale CategorySnapshotDto for name={}, event id={}", event.name(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        snapshotRepo.save(CategorySnapshotDto.toEntity(event, envelope.getVersion()));

        saveEvent(envelope);

        // TODO: hold this implementation for adding observability for other consumers later
//        try {
//            Envelope<CategorySnapshotDto> envelope = record.value();
//            CategorySnapshotDto payload = mapper.convertValue(envelope.getPayload(), CategorySnapshotDto.class);
//
//            // check version
//            CategorySnapshot existing = snapshotRepo
//                    .findByName(payload.name())
//                    .orElse(null);
//
//            if (existing == null || envelope.getVersion() > existing.getVersion()) {
//                snapshotRepo.save(CategorySnapshotDto.toEntity(payload, envelope.getVersion()));
//                meterRegistry.counter("categories.events.consumed").increment();
//            } else {
//                meterRegistry.counter("categories.events.ignored_stale").increment();
//            }
//        } catch (Exception e) {
//            meterRegistry.counter("categories.events.failed").increment();
//        }
    }
}
