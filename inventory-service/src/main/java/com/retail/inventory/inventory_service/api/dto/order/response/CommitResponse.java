package com.retail.inventory.inventory_service.api.dto.order.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;

import java.util.*;

public record CommitResponse(
        @JsonProperty("order_id") Long orderId,
        boolean successful,
        List<CommitLineItem> updatedQuantities,
        @JsonProperty("bad_items") Map<String, List<CommitLineItem>> badItems
) {
    public record CommitLineItem(
            String sku,
            int quantity
    ) { }

    public static CommitResponse badRequest(Long orderId, List<InventoryItem> items) {
        Map<String, List<CommitLineItem>> badItemsBuilder = new HashMap<>();
        List<CommitLineItem> notFound = new ArrayList<>();
        List<CommitLineItem> insufficientStock = new ArrayList<>();

        for (InventoryItem item : items) {
            if (item.getId() == -1) {
                notFound.add(
                        new CommitLineItem(
                                item.getProduct().getSku(),
                                item.getQuantity()
                        )
                );
            } else {
                insufficientStock.add(
                        new CommitLineItem(
                                item.getProduct().getSku(),
                                item.getQuantity()
                        )
                );
            }

            if (!notFound.isEmpty()) {
                badItemsBuilder.put("not_found", notFound);
            }
            if (!insufficientStock.isEmpty()) {
                badItemsBuilder.put("insufficient_stock", insufficientStock);
            }
        }

        return new CommitResponse(
                orderId,
                false,
                Collections.emptyList(),
                badItemsBuilder
        );
    }
}
