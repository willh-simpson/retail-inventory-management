package com.retail.inventory.inventory_service.api.dto.order.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.retail.inventory.common.messaging.InventoryReservationStatus;
import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;

import java.util.*;

public record ReservationResponse(
        @JsonProperty("order_id") Long orderId,
        boolean success,
        InventoryReservationStatus status,
        List<ReservationLineItem> items,
        @JsonProperty("bad_items") Map<String, List<ReservationResponse.ReservationLineItem>> badItems
) {
    public record ReservationLineItem(
            String sku,
            int quantity
    ) { }

    public static ReservationResponse badRequest(Long orderId, List<InventoryItem> badProducts) {
        Map<String, List<ReservationResponse.ReservationLineItem>> badItemsBuilder = new HashMap<>();
        List<ReservationResponse.ReservationLineItem> notFound = new ArrayList<>();
        List<ReservationResponse.ReservationLineItem> outOfStock = new ArrayList<>();
        List<ReservationResponse.ReservationLineItem> insufficientStock = new ArrayList<>();

        for (InventoryItem product : badProducts) {
            if (product.getId() == -1) {
                notFound.add(
                        new ReservationLineItem(
                            product.getProduct().getSku(),
                            product.getQuantity()
                        )
                );
            } else {
                if (product.getQuantity() <= 0) {
                    outOfStock.add(
                            new ReservationLineItem(
                                    product.getProduct().getSku(),
                                    product.getQuantity()
                            )
                    );
                } else {
                    insufficientStock.add(
                            new ReservationLineItem(
                                    product.getProduct().getSku(),
                                    product.getQuantity()
                            )
                    );
                }
            }
        }

        if (!notFound.isEmpty()) {
            badItemsBuilder.put("not_found", notFound);
        }
        if (!outOfStock.isEmpty()) {
            badItemsBuilder.put("out_of_stock", outOfStock);
        }
        if (!insufficientStock.isEmpty()) {
            badItemsBuilder.put("insufficient_stock", insufficientStock);
        }

        return new ReservationResponse(
                orderId,
                false,
                InventoryReservationStatus.FAILURE,
                Collections.emptyList(),
                badItemsBuilder
        );
    }
}
