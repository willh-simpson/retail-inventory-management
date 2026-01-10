package com.retail.inventory.order_service.infrastructure.model.order;

import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.OrderItem;

import java.time.Instant;
import java.util.List;

public record OrderCreatedEvent(
        Long orderId,
        String customerId,
        List<OrderItem> items,
        double total,
        Instant createdAt
) {
    public static OrderCreatedEvent fromEntity(Order order) {
        return new OrderCreatedEvent(
                order.getId(),
                order.getCustomerId(),
                order.getItems(),
                order.getTotal(),
                Instant.now()
        );
    }
}
