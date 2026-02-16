package com.retail.inventory.warehouse_service.api.controller.inventory;

import com.retail.inventory.warehouse_service.api.dto.request.inventory.CreateInventoryItemRequest;
import com.retail.inventory.warehouse_service.api.dto.response.inventory.InventoryItemResponse;
import com.retail.inventory.warehouse_service.application.service.inventory.InventoryService;
import com.retail.inventory.warehouse_service.domain.model.inventory.InventoryItem;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/warehouse/inventory")
public class InventoryController {
    private final InventoryService inventoryService;

    @PostMapping
    public ResponseEntity<InventoryItemResponse> createInventoryItem(@RequestBody CreateInventoryItemRequest req) {
        InventoryItem item = inventoryService.createInventoryItem(req);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(InventoryItemResponse.fromEntity(item));
    }

    @GetMapping("/{sku}")
    public ResponseEntity<InventoryItemResponse> getInventoryBySku(@PathVariable("sku") String sku) {
        InventoryItem item = inventoryService.getInventoryBySku(sku);

        return ResponseEntity.ok(InventoryItemResponse.fromEntity(item));
    }

    @GetMapping("/section/{section_id}")
    public ResponseEntity<List<InventoryItemResponse>> getInventoryBySectionId(@PathVariable("section_id") Long sectionId) {
        List<InventoryItem> items = inventoryService.getInventoryBySectionId(sectionId);

        return ResponseEntity.ok(InventoryItemResponse.fromEntityList(items));
    }
}
