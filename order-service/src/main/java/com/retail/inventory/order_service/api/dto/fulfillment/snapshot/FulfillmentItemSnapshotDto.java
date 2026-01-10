package com.retail.inventory.order_service.api.dto.fulfillment.snapshot;

import com.retail.inventory.order_service.domain.model.document.fulfillment.FulfillmentSnapshot;

public record FulfillmentItemSnapshotDto(
        String productSku,
        Integer quantity,
        Double unitPrice,
        Double totalPrice
) {
    public static FulfillmentItemSnapshotDto fromEntity(FulfillmentSnapshot.FulfillmentItemSnapshot snapshot) {
        if (snapshot == null)
            return null;

        return new FulfillmentItemSnapshotDto(
                snapshot.getProductSku(),
                snapshot.getQuantity(),
                snapshot.getUnitPrice(),
                snapshot.getTotalPrice()
        );
    }
}
