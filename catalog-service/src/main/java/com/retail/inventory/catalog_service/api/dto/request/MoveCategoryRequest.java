package com.retail.inventory.catalog_service.api.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MoveCategoryRequest(
        @JsonProperty("new_parent_id") String newParentId
) {
}
