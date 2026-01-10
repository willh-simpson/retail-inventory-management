package com.retail.inventory.order_service.api.dto.order.request;

import com.retail.inventory.order_service.domain.model.order.OrderItem;

import java.util.List;

public record ReservationRequest(
        List<OrderItem> items
) {
    @Override
    public String toString() {
        StringBuilder itemsBuilder = new StringBuilder();

        for (OrderItem item : this.items) {
            if (!itemsBuilder.isEmpty()) {
                itemsBuilder.append(", ");
            }

            itemsBuilder
                    .append("{ sku=")
                    .append(item.getSku())
                    .append(", quantity=")
                    .append(item.getQuantity())
                    .append(", price=")
                    .append(item.getPrice())
                    .append(" }");
        }

        return "ReservationRequest -> [ %s ] ".formatted(itemsBuilder);
    }
}
