package com.retail.inventory.warehouse_service.infrastructure.messaging.producer;

import com.retail.inventory.warehouse_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.warehouse_service.infrastructure.event.repository.EventVersionRepository;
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
