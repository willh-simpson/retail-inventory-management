package com.retail.inventory.inventory_service.infrastructure.messaging.producer;

import com.retail.inventory.inventory_service.domain.model.event.EventVersion;
import com.retail.inventory.inventory_service.domain.repository.event.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.CategorySnapshot;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public abstract class EventProducer {
    private final EventVersionRepository evRepo;

    protected EventLineItem incrementVersion(String aggregateType, String aggregateKey) {
        String aggregate = EventVersion.makeAggregateKey(aggregateType, aggregateKey);
        Long nextVersion = evRepo.incrementAndGetVersion(aggregate);

        return new EventLineItem(
                aggregate,
                nextVersion
        );
    }

    protected record EventLineItem(
            String aggregateKey,
            long version
    ) { }
}
