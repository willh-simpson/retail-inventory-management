package com.retail.inventory.warehouse_service.api.dto.response.manifest;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.retail.inventory.warehouse_service.domain.model.manifest.ManifestSection;
import com.retail.inventory.warehouse_service.domain.model.metadata.UserRole;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ManifestSectionResponse(
        @JsonProperty("store_id") String storeId,
        @JsonProperty("order_date") LocalDate orderDate,
        @JsonProperty("section_code") String sectionCode,
        List<LineItem> items,
        @JsonProperty("created_by_user_id") String createdByUserId,
        @JsonProperty("created_by_user_role") UserRole createdByUserRole,
        ManifestSection.Status status,
        @JsonProperty("approved_by_manager_id") String approvedByManagerId,
        @JsonProperty("approved_at") Instant approvedAt,
        @JsonProperty("last_updated") Instant lastUpdated
) {
    public record LineItem(
            String sku,
            int quantity
    ) { }

    public static ManifestSectionResponse fromEntity(ManifestSection manifestSection) {
        return new ManifestSectionResponse(
                manifestSection.getStoreId(),
                manifestSection.getOrderDate(),
                manifestSection.getSectionCode(),
                manifestSection.getItems()
                        .stream()
                        .map(item ->
                                new LineItem(
                                        item.getSku(),
                                        item.getQuantity()
                                )
                        )
                        .toList(),
                manifestSection.getCreatedByUserId(),
                manifestSection.getCreatedByUserRole(),
                manifestSection.getStatus(),
                manifestSection.getApprovedByManagerId(),
                manifestSection.getApprovedAt(),
                manifestSection.getLastUpdated()
        );
    }
}
