package com.retail.inventory.catalog_service.api.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CategoryRequest(
        String name,
        String description,
        @JsonProperty("parent_id") String parentId
) {
}
