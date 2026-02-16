package com.retail.inventory.inventory_service.infrastructure.builder;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.infrastructure.model.fulfillment.OrderFulfilledEvent;
import com.retail.inventory.inventory_service.infrastructure.model.fulfillment.OrderFulfillmentFailedEvent;
import com.retail.inventory.inventory_service.infrastructure.model.warehouse.WarehouseFulfillmentCompletedEvent;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@NoArgsConstructor
public final class TestEnvelopeFactory {

    public static Envelope<OrderFulfilledEvent> orderFulfilled(
            String eventId,
            String orderId,
            String sku,
            int quantity,
            Long version
    ) {
        return Envelope.<OrderFulfilledEvent>builder()
                .eventId(eventId)
                .eventType(EventType.ORDER_FULFILLED)
                .aggregateKey("ORDER_FULFILLED:" + orderId)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new OrderFulfilledEvent(
                                Long.valueOf(orderId),
                                List.of(
                                        new OrderFulfilledEvent.OrderFulfilledItem(
                                                sku,
                                                quantity
                                        )
                                )
                        )
                )
                .build();
    }

    public static Envelope<OrderFulfillmentFailedEvent> orderFulfillmentFailed(
            String eventId,
            String orderId,
            String sku,
            int quantity,
            Long version
    ) {
        return Envelope.<OrderFulfillmentFailedEvent>builder()
                .eventId(eventId)
                .eventType(EventType.ORDER_FULFILLMENT_FAILED)
                .aggregateKey("ORDER_FULFILLMENT_FAILED:" + orderId)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new OrderFulfillmentFailedEvent(
                                Long.valueOf(orderId),
                                List.of(
                                        new OrderFulfillmentFailedEvent.OrderFulfillmentFailedItem(
                                                sku,
                                                quantity
                                        )
                                )
                        )
                )
                .build();
    }

    public static Envelope<WarehouseFulfillmentCompletedEvent> warehouseFulfillmentCompleted(
            String eventId,
            WarehouseFulfillmentCompletedEvent payload,
            Long version
    ) {
        return Envelope.<WarehouseFulfillmentCompletedEvent>builder()
                .eventId(eventId)
                .eventType(EventType.WAREHOUSE_FULFILLMENT_COMPLETED)
                .aggregateKey("WAREHOUSE_FULFILLMENT:" + payload.fulfillmentManifestId())
                .version(version)
                .timestamp(Instant.now())
                .payload(payload)
                .build();
    }
}
