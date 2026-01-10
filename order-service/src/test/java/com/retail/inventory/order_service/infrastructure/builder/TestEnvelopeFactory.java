package com.retail.inventory.order_service.infrastructure.builder;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.order_service.api.dto.inventory.CategorySnapshotDto;
import com.retail.inventory.order_service.api.dto.inventory.InventorySnapshotDto;
import com.retail.inventory.order_service.api.dto.inventory.ProductSnapshotDto;
import com.retail.inventory.order_service.domain.model.order.OrderItem;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.StockCommitmentFailedEvent;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.StockCommittedEvent;
import com.retail.inventory.order_service.infrastructure.model.order.OrderCreatedEvent;
import com.retail.inventory.order_service.infrastructure.model.order.ReservationReleasedEvent;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@NoArgsConstructor
public final class TestEnvelopeFactory {

    public static Envelope<OrderCreatedEvent> orderCreated(
            String eventId,
            String orderId,
            String customerId,
            String sku,
            int quantity,
            double price,
            double total,
            Long version
    ) {
        return Envelope.<OrderCreatedEvent>builder()
                .eventId(eventId)
                .eventType(EventType.ORDER_CREATED)
                .aggregateKey("ORDER_CREATED:" + orderId)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new OrderCreatedEvent(
                                Long.valueOf(orderId),
                                customerId,
                                List.of(
                                        new OrderItem(
                                                sku,
                                                quantity,
                                                price
                                        )
                                ),
                                total,
                                Instant.now()
                        )
                )
                .build();
    }

    public static Envelope<ReservationReleasedEvent> reservationReleased(
            String eventId,
            String orderId,
            String reason,
            Long version
    ) {
        return Envelope.<ReservationReleasedEvent>builder()
                .eventId(eventId)
                .eventType(EventType.INVENTORY_RESERVATION_RELEASED)
                .aggregateKey("RESERVATION_RELEASED:" + orderId)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new ReservationReleasedEvent(
                                Long.valueOf(orderId),
                                reason
                        )
                )
                .build();
    }

    public static Envelope<StockCommittedEvent> stockCommitted(
            String eventId,
            String orderId,
            String sku,
            int quantity,
            Long version
    ) {
        return Envelope.<StockCommittedEvent>builder()
                .eventId(eventId)
                .eventType(EventType.INVENTORY_COMMITTED)
                .aggregateKey("COMMITMENT:" + orderId)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new StockCommittedEvent(
                                Long.valueOf(orderId),
                                List.of(
                                        new StockCommittedEvent.CommitLineItem(
                                                sku,
                                                quantity
                                        )
                                )
                        )
                )
                .build();
    }

    public static Envelope<StockCommitmentFailedEvent> stockCommitmentFailed(
            String eventId,
            String orderId,
            String reason,
            Long version
    ) {
        return Envelope.<StockCommitmentFailedEvent>builder()
                .eventId(eventId)
                .eventType(EventType.INVENTORY_COMMITMENT_FAILED)
                .aggregateKey("COMMITMENT_FAILED:" + orderId)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new StockCommitmentFailedEvent(
                                Long.valueOf(orderId),
                                reason
                        )
                )
                .build();
    }

    public static Envelope<CategorySnapshotDto> categorySnapshot(
            String eventId,
            String name,
            String description,
            Long version
    ) {
        return Envelope.<CategorySnapshotDto>builder()
                .eventId(eventId)
                .eventType(EventType.CATEGORY_CREATED)
                .aggregateKey("CATEGORY:" + name)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new CategorySnapshotDto(
                                name,
                                description
                        )
                )
                .build();
    }

    public static Envelope<InventorySnapshotDto> inventorySnapshot(
            String eventId,
            String sku,
            int quantity,
            Long version
    ) {
        return Envelope.<InventorySnapshotDto>builder()
                .eventId(eventId)
                .eventType(EventType.INVENTORY_CREATED)
                .aggregateKey("INVENTORY:" + sku)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new InventorySnapshotDto(
                                sku,
                                quantity,
                                "aisle 1",
                                Instant.now()
                        )
                )
                .build();
    }

    public static Envelope<ProductSnapshotDto> productSnapshot(
            String eventId,
            String sku,
            double price,
            Long version
    ) {
        return Envelope.<ProductSnapshotDto>builder()
                .eventId(eventId)
                .eventType(EventType.PRODUCT_CREATED)
                .aggregateKey("PRODUCT:" + sku)
                .version(version)
                .timestamp(Instant.now())
                .payload(
                        new ProductSnapshotDto(
                                sku,
                                "test",
                                "test desc",
                                price,
                                Map.of(
                                        "category", "test cat"
                                )
                        )
                )
                .build();
    }
}
