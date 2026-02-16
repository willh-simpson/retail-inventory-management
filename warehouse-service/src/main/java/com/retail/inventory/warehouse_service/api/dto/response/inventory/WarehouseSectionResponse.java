package com.retail.inventory.warehouse_service.api.dto.response.inventory;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.retail.inventory.warehouse_service.domain.model.inventory.WarehouseSection;

public record WarehouseSectionResponse(
        String name,
        String code,
        @JsonProperty("parent_section") WarehouseSectionResponse parentSection
) {
    public static WarehouseSectionResponse fromEntity(WarehouseSection section) {
        WarehouseSection parent = section.getParent();

        return new WarehouseSectionResponse(
                section.getName(),
                section.getCode(),
                parent == null
                        ? null
                        : new WarehouseSectionResponse(
                                parent.getName(),
                                parent.getCode(),
                                null
                )
        );
    }
}
