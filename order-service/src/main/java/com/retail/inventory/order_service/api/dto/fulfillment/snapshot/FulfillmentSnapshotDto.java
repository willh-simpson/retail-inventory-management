package com.retail.inventory.order_service.api.dto.fulfillment.snapshot;

import com.retail.inventory.order_service.domain.model.document.fulfillment.FulfillmentSnapshot;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record FulfillmentSnapshotDto(
        String id,
        String orderId,
        String status,
        Instant timestamp,
        List<FulfillmentItemSnapshotDto> items,
        Map<String, Object> metadata
) {
    public static FulfillmentSnapshotDto fromEntity(FulfillmentSnapshot snapshot) {
        if (snapshot == null)
            return null;

        return new FulfillmentSnapshotDto(
                snapshot.getId(),
                snapshot.getOrderId(),
                snapshot.getStatus(),
                snapshot.getTimestamp(),
                snapshot.getItems()
                        .stream()
                        .map(FulfillmentItemSnapshotDto::fromEntity)
                        .collect(Collectors.toList()),
                snapshot.getMetadata()
        );
    }
}
