package com.retail.inventory.warehouse_service.infrastructure.builder;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.warehouse_service.infrastructure.model.fulfillment.WarehouseFulfillmentCompletedEvent;
import com.retail.inventory.warehouse_service.infrastructure.model.manifest.OrderManifestSubmittedEvent;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@NoArgsConstructor
public class TestEnvelopeFactory {

    public static Envelope<WarehouseFulfillmentCompletedEvent> warehouseFulfillmentCompleted(
            String eventId,
            String fulfillmentManifestId,
            String storeId,
            LocalDate orderDate,
            List<WarehouseFulfillmentCompletedEvent.Section> sections,
            Long version
    ) {
        return Envelope.<WarehouseFulfillmentCompletedEvent>builder()
                .eventId(eventId)
                .eventType(EventType.WAREHOUSE_FULFILLMENT_COMPLETED)
                .aggregateKey("WAREHOUSE_FULFILLMENT:" + storeId + "-" + orderDate)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new WarehouseFulfillmentCompletedEvent(
                                fulfillmentManifestId,
                                storeId,
                                orderDate,
                                sections
                        )
                )
                .build();
    }

    public static Envelope<OrderManifestSubmittedEvent> orderManifestSubmitted(
            String eventId,
            String orderManifestId,
            String storeId,
            LocalDate orderDate,
            Long version
    ) {
        return Envelope.<OrderManifestSubmittedEvent>builder()
                .eventId(eventId)
                .eventType(EventType.WAREHOUSE_ORDER_MANIFEST_SUBMITTED)
                .aggregateKey("WAREHOUSE_ORDER_MANIFEST:" + storeId + "-" + orderDate)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new OrderManifestSubmittedEvent(
                                orderManifestId,
                                storeId,
                                orderDate
                        )
                )
                .build();
    }
}
