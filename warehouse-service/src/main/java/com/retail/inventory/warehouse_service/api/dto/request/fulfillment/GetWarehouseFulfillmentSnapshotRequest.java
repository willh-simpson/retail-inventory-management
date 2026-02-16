package com.retail.inventory.warehouse_service.api.dto.request.fulfillment;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record GetWarehouseFulfillmentSnapshotRequest(
        @JsonProperty("store_id") String storeId,
        @JsonProperty("order_date") LocalDate orderDate
) {
}
