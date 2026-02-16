package com.retail.inventory.warehouse_service.api.dto.request.manifest;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.retail.inventory.warehouse_service.domain.model.metadata.UserRole;

import java.time.LocalDate;
import java.util.List;

public record CreateManifestSectionRequest(
        @JsonProperty("store_id") String storeId,
        @JsonProperty("order_date") LocalDate orderDate,
        @JsonProperty("section_code") String sectionCode,
        List<LineItem> items,
        @JsonProperty("created_by_user_id") String createdByUserId,
        @JsonProperty("created_by_user_role") UserRole createdByUserRole
) {
    public record LineItem(
        String sku,
        int quantity
    ) { }
}
