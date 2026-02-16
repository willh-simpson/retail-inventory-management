package com.retail.inventory.order_service.domain.model.document.fulfillment;

import com.retail.inventory.order_service.api.dto.fulfillment.response.FulfillmentResult;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
@NoArgsConstructor
@Document(collection = "fulfillment_snapshots")
public class FulfillmentSnapshot {
    @Id
    private String id;

    @Field("order_id")
    private String orderId;
    @Field("status")
    private String status; // OrderStatus as string
    @Field("timestamp")
    private Instant timestamp;
    @Field("items")
    private List<FulfillmentItemSnapshot> items;
    @Field("metadata")
    private Map<String, Object> metadata;

    public FulfillmentSnapshot(
            String orderId,
            String status,
            List<FulfillmentItemSnapshot> items,
            Map<String, Object> metadata
    ) {
        this.orderId = orderId;
        this.status = status;
        this.timestamp = Instant.now();
        this.items = items;
        this.metadata = new HashMap<>(metadata);
    }

    public void process(OrderStatus status, FulfillmentResult result) {
        this.status = status.toString();

        if (result.successful()) {
            metadata.putAll(result.metadata());
        } else {
            metadata.put("failure_reason", result.failureReason());
        }
    }

    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FulfillmentItemSnapshot {
        @Field("product_sku")
        private String productSku;
        @Field("quantity")
        private Integer quantity;
        @Field("unit_price")
        private Double unitPrice;
        @Field("total_price")
        private Double totalPrice;
    }
}
