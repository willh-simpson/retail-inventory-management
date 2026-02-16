package com.retail.inventory.warehouse_service.domain.model.manifest;

import com.retail.inventory.warehouse_service.domain.model.metadata.UserRole;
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
@Document(collection = "manifest_section")
public class ManifestSection {
    @Id
    private String id;

    @Field("store_id")
    private String storeId;
    @Field("order_date")
    private LocalDate orderDate;

    @Setter
    @Field("section_code")
    private String sectionCode;
    @Field("items")
    private List<LineItem> items;
    @Field("created_by_user_id")
    private String createdByUserId;
    @Field("created_by_user_role")
    private UserRole createdByUserRole;
    @Setter
    @Field("status")
    private Status status;
    @Setter
    @Field("approved_by_manager_id")
    private String approvedByManagerId;

    @Setter
    @Field("approved_at")
    private Instant approvedAt;
    @Setter
    @Field("last_updated")
    private Instant lastUpdated;

    public enum Status {
        IN_PROGRESS,
        COMPLETE,
        APPROVED
    }

    public ManifestSection(
            String storeId,
            LocalDate orderDate,
            String sectionCode,
            List<LineItem> items,
            String createdByUserId,
            UserRole createdByUserRole
    ) {
        this.storeId = storeId;
        this.orderDate = orderDate;

        this.sectionCode = sectionCode;
        this.items = new ArrayList<>(items);
        this.createdByUserId = createdByUserId;
        this.createdByUserRole = createdByUserRole;

        this.status = Status.IN_PROGRESS;

        update();
    }

    public void setItems(List<LineItem> items) {
        this.items = new ArrayList<>(items);
    }

    public void update() {
        lastUpdated = Instant.now();
    }

    public void complete() {
        status = Status.COMPLETE;
        update();
    }

    public void approve(String approvedByManagerId) {
        this.approvedByManagerId = approvedByManagerId;

        status = Status.APPROVED;
        approvedAt = Instant.now();
    }

    @AllArgsConstructor
    @Getter
    public static class LineItem {
        @Field("sku")
        private String sku;
        @Setter
        @Field("quantity")
        private int quantity;
    }
}
