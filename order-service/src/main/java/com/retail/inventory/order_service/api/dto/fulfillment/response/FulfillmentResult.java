package com.retail.inventory.order_service.api.dto.fulfillment.response;

import com.retail.inventory.order_service.domain.model.document.fulfillment.FulfillmentSnapshot;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public record FulfillmentResult(
        boolean successful,
        List<FulfillmentSnapshot.FulfillmentItemSnapshot> items,
        Map<String, Object> metadata,
        String failureReason
) {
    public static final String ORDER_NOT_FOUND = "Order not found";
    public static final String PRODUCT_NOT_FOUND = "Product not found";

    public static final String NO_ITEMS = "No items";
    public static final String INVALID_QUANTITY = "Invalid quantity";
    public static final String INVALID_PRICE = "Invalid price";
    public static final String INSUFFICIENT_INVENTORY = "Inventory insufficient";
    public static final String ORDER_CANCELLED = "Order already cancelled";
    public static final String ITEM_MALFORMED = "Item malformed";
    public static final String EVENT_MALFORMED = "Event malformed";

    public static final String SYSTEM_TIMEOUT = "External system timeout";
    public static final String PROCESSOR_ERROR = "Processor error";

    public static FulfillmentResult success(List<FulfillmentSnapshot.FulfillmentItemSnapshot> items, Map<String, Object> metadata) {
        return new FulfillmentResult(
                true,
                items,
                metadata,
                null
        );
    }

    public static FulfillmentResult failure(String reason) {
        return new FulfillmentResult(
                false,
                Collections.emptyList(),
                Collections.emptyMap(),
                reason
        );
    }
}
