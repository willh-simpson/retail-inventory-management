package com.retail.inventory.order_service.api.dto.order.response;

import com.retail.inventory.common.messaging.InventoryReservationStatus;

public record ReservationResponse(
        boolean successful,
        InventoryReservationStatus status,
        String message
) {
    public static ReservationResponse error(String message) {
        return new ReservationResponse(
                false,
                InventoryReservationStatus.ERROR,
                message
        );
    }

    public static ReservationResponse success() {
        return new ReservationResponse(
                true,
                InventoryReservationStatus.SUCCESS,
                "Items reserved successfully"
        );
    }

    public static ReservationResponse failure(String message) {
        return new ReservationResponse(
                false,
                InventoryReservationStatus.FAILURE,
                message
        );
    }
}
