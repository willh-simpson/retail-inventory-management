package com.retail.inventory.warehouse_service.api.dto.request.inventory;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.Nullable;

public record CreateWarehouseSectionRequest(
        String name,
        String code,
        @JsonProperty("parent_section_id") @Nullable Long parentSectionId
) {
}
