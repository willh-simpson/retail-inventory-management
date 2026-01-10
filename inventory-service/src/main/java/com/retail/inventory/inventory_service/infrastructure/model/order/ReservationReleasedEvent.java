package com.retail.inventory.inventory_service.infrastructure.model.order;

public record ReservationReleasedEvent(
        Long orderId,
        String reason
) {
    public static final String CANCELLED = "CANCELLED";
    public static final String FAILED = "FAILED";
}
