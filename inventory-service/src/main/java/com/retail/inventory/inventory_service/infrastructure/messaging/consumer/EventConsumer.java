package com.retail.inventory.inventory_service.infrastructure.messaging.consumer;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.inventory_service.infrastructure.event.model.ProcessedEvent;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.event.repository.ProcessedEventRepository;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public abstract class EventConsumer {
    private EventVersionRepository evRepo;
    private ProcessedEventRepository processedRepo;

    protected boolean isStale(Envelope<?> envelope) {
        String aggregateKey = envelope.getAggregateKey();
        Long incomingVersion = envelope.getVersion();
        Long existingVersion = evRepo.findVersion(aggregateKey);

        if (existingVersion != null && incomingVersion <= existingVersion)
            return true;

        evRepo.upsertVersion(aggregateKey, incomingVersion);

        return false;
    }

    protected boolean isDuplicate(String eventId) {
        return processedRepo.existsById(eventId);
    }

    protected ProcessedEvent saveEvent(Envelope<?> envelope) {
        return processedRepo.save(
                new ProcessedEvent(
                        envelope.getEventId(),
                        envelope.getEventType().name(),
                        envelope.getAggregateKey()
                )
        );
    }
}
