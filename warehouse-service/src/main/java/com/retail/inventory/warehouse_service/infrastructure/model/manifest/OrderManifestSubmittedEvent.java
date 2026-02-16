package com.retail.inventory.warehouse_service.infrastructure.model.manifest;

import com.retail.inventory.warehouse_service.domain.model.manifest.OrderManifest;

import java.time.LocalDate;

public record OrderManifestSubmittedEvent(
        String orderManifestId,
        String storeId,
        LocalDate orderDate
) {
    public static OrderManifestSubmittedEvent fromManifest(OrderManifest manifest) {
        return new OrderManifestSubmittedEvent(
                manifest.getId(),
                manifest.getStoreId(),
                manifest.getOrderDate()
        );
    }
}
