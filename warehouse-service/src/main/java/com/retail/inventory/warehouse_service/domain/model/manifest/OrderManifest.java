package com.retail.inventory.warehouse_service.domain.model.manifest;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@Getter
@Document("order_manifest")
public class OrderManifest {
    @Id
    private String id;

    @Field("store_id")
    private String storeId;
    @Field("order_date")
    private LocalDate orderDate;
    @Setter
    @Field("sections")
    private List<Section> sections;

    @Field("created_at")
    private Instant createdAt;

    public OrderManifest(
            String storeId,
            LocalDate orderDate,
            List<Section> sections
    ) {
        this.storeId = storeId;
        this.orderDate = orderDate;
        this.sections = new ArrayList<>(sections);

        this.createdAt = Instant.now();
    }

    @AllArgsConstructor
    @Getter
    public static class Section {
        @Field("section_code")
        private String sectionCode;
        @Field("items")
        private List<LineItem> items;
    }

    @AllArgsConstructor
    @Getter
    public static class LineItem {
        @Field("sku")
        private String sku;
        @Field("requested_quantity")
        private int requestedQuantity;
    }
}
