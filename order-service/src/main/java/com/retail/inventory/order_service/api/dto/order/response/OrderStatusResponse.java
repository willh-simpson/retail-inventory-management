package com.retail.inventory.order_service.api.dto.order.response;

import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;

import java.time.Instant;
import java.util.List;

public record OrderStatusResponse(
        Long orderId,
        OrderStatus status,
        List<StatusHistoryItem> history
) {
    public record StatusHistoryItem(
            OrderStatus previous,
            OrderStatus current,
            Instant timestamp
    ) { }
}
