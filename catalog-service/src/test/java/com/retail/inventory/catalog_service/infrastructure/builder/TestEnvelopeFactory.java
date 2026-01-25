package com.retail.inventory.catalog_service.infrastructure.builder;

import com.retail.inventory.catalog_service.infrastructure.model.inventory.InventoryAvailabilityUpdatedEvent;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.InventorySnapshot;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.ProductSnapshot;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@NoArgsConstructor
public class TestEnvelopeFactory {

    public static Envelope<InventorySnapshot> inventorySnapshot(
            String eventId,
            EventType eventType,
            String sku,
            int availableQuantity,
            int reservedQuantity,
            String location,
            Long version
    ) {
        return Envelope.<InventorySnapshot>builder()
                .eventId(eventId)
                .eventType(eventType)
                .aggregateKey("INVENTORY:" + sku)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new InventorySnapshot(
                                sku,
                                availableQuantity,
                                reservedQuantity,
                                location,
                                Instant.now()
                        )
                )
                .build();
    }

    public static Envelope<ProductSnapshot> productSnapshot(
            String eventId,
            EventType eventType,
            String sku,
            double price,
            String categoryId,
            Long version
    ) {
        return Envelope.<ProductSnapshot>builder()
                .eventId(eventId)
                .eventType(eventType)
                .aggregateKey("PRODUCT:" + sku)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new ProductSnapshot(
                                sku,
                                "product 1",
                                "desc",
                                price,
                                Map.of(
                                        "category", categoryId
                                )
                        )
                )
                .build();
    }

    public static Envelope<InventoryAvailabilityUpdatedEvent> inventoryAvailabilityUpdated(
            String eventId,
            String sku,
            int availableQuantity,
            int reservedQuantity,
            Long version
    ) {
        return Envelope.<InventoryAvailabilityUpdatedEvent>builder()
                .eventId(eventId)
                .eventType(EventType.INVENTORY_UPDATED)
                .aggregateKey("AVAILABILITY_UPDATED:" + sku)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new InventoryAvailabilityUpdatedEvent(
                                sku,
                                availableQuantity,
                                reservedQuantity
                        )
                )
                .build();
    }
}
