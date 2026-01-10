package com.retail.inventory.order_service.application.service.fulfillment;

import com.retail.inventory.order_service.api.dto.fulfillment.response.FulfillmentResult;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.OrderItem;
import com.retail.inventory.order_service.domain.model.document.fulfillment.FulfillmentSnapshot;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

@Component
public class FulfillmentProcessor {
    private static final String processorId = "FULFILLMENT_PROCESSOR_1.0";

    private enum AutomationMode {
        AUTO("AUTO"),
        MANUAL("MANUAL");

        private final String mode;

        AutomationMode(String mode) {
            this.mode = mode;
        }

        @Override
        public String toString() {
            return mode;
        }
    }

    public FulfillmentResult process(Order order) {
        long start = System.currentTimeMillis();

        // validate basic order structure
        if (order == null)
            return FulfillmentResult.failure(FulfillmentResult.ORDER_NOT_FOUND);
        if (order.getItems() == null || order.getItems().isEmpty())
            return FulfillmentResult.failure(FulfillmentResult.NO_ITEMS);

        // validate each individual item
        List<FulfillmentSnapshot.FulfillmentItemSnapshot> snapshots = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            if (item == null)
                return FulfillmentResult.failure(FulfillmentResult.ITEM_MALFORMED);
            if (item.getQuantity() <= 0)
                return FulfillmentResult.failure(FulfillmentResult.INVALID_QUANTITY);
            if (item.getPrice() < 0)
                return FulfillmentResult.failure(FulfillmentResult.INVALID_PRICE);

            FulfillmentSnapshot.FulfillmentItemSnapshot snapshot = new FulfillmentSnapshot.FulfillmentItemSnapshot(
                    item.getSku(),
                    item.getQuantity(),
                    item.getPrice(),
                    item.getTotal()
            );

            snapshots.add(snapshot);
        }

        // relevant metadata
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("fulfilled_timestamp", Instant.now().toString());
        metadata.put("fulfillment_batch_id", UUID.randomUUID().toString());
        metadata.put("processor_id", processorId);
        metadata.put("processing_time_ms", System.currentTimeMillis() - start);
        metadata.put("automation_mode", AutomationMode.AUTO);

        return FulfillmentResult.success(snapshots, metadata);
    }
}
