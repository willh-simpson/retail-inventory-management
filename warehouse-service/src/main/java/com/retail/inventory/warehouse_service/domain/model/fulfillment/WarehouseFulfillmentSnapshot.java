package com.retail.inventory.warehouse_service.domain.model.fulfillment;

import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@NoArgsConstructor
@Getter
@Document(collection = "warehouse_fulfillment_manifest")
public class WarehouseFulfillmentSnapshot {
    @Id
    private String id;

    @Field("store_id")
    private String storeId;
    @Field("order_date")
    private LocalDate orderDate;
    @Field("sections")
    private List<Section> sections;
    @Setter
    @Field("status")
    private Status status;

    @Field("created_at")
    private Instant createdAt;

    public enum Status {
        CREATED,
        DELIVERED
    }

    public WarehouseFulfillmentSnapshot(
            String storeId,
            LocalDate orderDate,
            List<Section> sections
    ) {
        this.storeId = storeId;
        this.orderDate = orderDate;
        this.sections = sections;

        this.status = Status.CREATED;
        this.createdAt = Instant.now();
    }

    public boolean isDelivered() {
        return status == Status.DELIVERED;
    }

    @AllArgsConstructor
    @Getter
    public static class Section {
        @Field("section_code")
        private String sectionCode;
        @Field("items")
        private List<LineItem> items;
        @Field("item_metadata")
        private List<ItemMetadata> itemMetadata;
    }

    @AllArgsConstructor
    @Getter
    public static class LineItem {
        @Field("sku")
        private String sku;
        @Field("requested_quantity")
        private int requestedQuantity;
        @Field("fulfilled_quantity")
        private int fulfilledQuantity;
    }

    @AllArgsConstructor
    @Getter
    public static class ItemMetadata {
        @Field("sku")
        private String sku;
        @Field("status")
        private ItemStatus status;
        @Field("message")
        private String message;

        public enum ItemStatus {
            TEMPORARILY_OUT_OF_STOCK,
            DISCONTINUED,
            RECALLED,
            SEASONAL,
            DOES_NOT_EXIST,
            MALFORMED_REQUEST
        }
    }
}
