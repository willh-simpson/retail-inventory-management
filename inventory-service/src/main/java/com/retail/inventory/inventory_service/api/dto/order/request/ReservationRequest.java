package com.retail.inventory.inventory_service.api.dto.order.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record ReservationRequest(
        @JsonProperty("order_id") Long orderId,
        List<ReservationLineItem> items
) {
    public record ReservationLineItem(
            String sku,
            int quantity
    ) { }
}
