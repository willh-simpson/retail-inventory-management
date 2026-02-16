package com.retail.inventory.warehouse_service.api.controller.fulfillment;

import com.retail.inventory.warehouse_service.api.dto.request.fulfillment.GetWarehouseFulfillmentSnapshotRequest;
import com.retail.inventory.warehouse_service.api.dto.response.fulfillment.WarehouseFulfillmentSnapshotResponse;
import com.retail.inventory.warehouse_service.application.service.fulfillment.WarehouseFulfillmentService;
import com.retail.inventory.warehouse_service.domain.model.fulfillment.WarehouseFulfillmentSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/warehouse/fulfillment")
public class WarehouseFulfillmentController {
    private final WarehouseFulfillmentService fulfillmentService;

    @GetMapping
    public ResponseEntity<WarehouseFulfillmentSnapshotResponse> getFulfillmentSnapshotByStoreIdAndOrderDate(@RequestBody GetWarehouseFulfillmentSnapshotRequest req) {
        WarehouseFulfillmentSnapshot snapshot = fulfillmentService.getFulfillmentSnapshotByStoreIdAndOrderDate(req);

        return ResponseEntity.ok(WarehouseFulfillmentSnapshotResponse.fromSnapshot(snapshot));
    }

    @PutMapping("/{snapshot_id}/deliver")
    public ResponseEntity<WarehouseFulfillmentSnapshotResponse> markDelivered(@PathVariable("snapshot_id") String snapshotId) {
        WarehouseFulfillmentSnapshot snapshot = fulfillmentService.markDelivered(snapshotId);

        return ResponseEntity.ok(WarehouseFulfillmentSnapshotResponse.fromSnapshot(snapshot));
    }
}
