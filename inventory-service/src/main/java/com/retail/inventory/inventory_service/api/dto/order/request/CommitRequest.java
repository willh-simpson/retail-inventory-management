package com.retail.inventory.inventory_service.api.dto.order.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record CommitRequest(
    @JsonProperty("order_id") Long orderId,
    List<CommitLineItem> items
) {
    public record CommitLineItem(
            String sku,
            int quantity
    ) { }
}
