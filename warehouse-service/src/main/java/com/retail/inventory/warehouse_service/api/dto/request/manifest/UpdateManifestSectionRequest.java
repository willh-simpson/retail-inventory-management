package com.retail.inventory.warehouse_service.api.dto.request.manifest;

import java.util.List;

public record UpdateManifestSectionRequest(
        List<LineItem> items
) {
    public record LineItem(
            String sku,
            int quantity
    ) { }
}
