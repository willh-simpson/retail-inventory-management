package com.retail.inventory.inventory_service.api.controller;

import com.retail.inventory.inventory_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.inventory_service.api.dto.order.response.ReservationResponse;
import com.retail.inventory.inventory_service.api.dto.order.request.CommitRequest;
import com.retail.inventory.inventory_service.api.dto.order.response.CommitResponse;
import com.retail.inventory.inventory_service.api.dto.inventory.response.InventoryItemResponse;
import com.retail.inventory.inventory_service.api.dto.inventory.request.InventoryRequest;
import com.retail.inventory.inventory_service.application.service.InventoryService;
import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * implement application to server connection with "inventory" table in postgres db
 */
@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<InventoryItemResponse> addInventoryItem(@RequestBody InventoryRequest req) {
        InventoryItem item = service.addInventoryItem(req);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(InventoryItemResponse.fromEntity(item));
    }

    @GetMapping("/{product_id}")
    public ResponseEntity<InventoryItemResponse> getInventoryItem(@PathVariable("product_id") Long productId) {
        InventoryItem item = service.getInventoryItem(productId);

        return ResponseEntity.ok(InventoryItemResponse.fromEntity(item));
    }

    @GetMapping("/sku/{product_sku}")
    public ResponseEntity<InventoryItemResponse> getInventoryItemBySku(@PathVariable("product_sku") String productSku) {
        InventoryItem item = service.getInventoryItemBySku(productSku);

        return ResponseEntity.ok(InventoryItemResponse.fromEntity(item));
    }

    @GetMapping
    public ResponseEntity<List<InventoryItemResponse>> getAllInventory() {
        List<InventoryItem> items = service.getAllInventory();

        return ResponseEntity.ok(InventoryItemResponse.fromEntityList(items));
    }

    @PutMapping("/reserve")
    @Transactional
    public ResponseEntity<ReservationResponse> reserve(@RequestBody ReservationRequest req) {
        ReservationResponse res = service.reserveStock(req);

        if (!res.success()) {
            return ResponseEntity.badRequest()
                    .body(res);
        } else {
            return ResponseEntity.ok(res);
        }
    }

    @PutMapping("/commit")
    public ResponseEntity<CommitResponse> commit(@RequestBody CommitRequest req) {
        CommitResponse res = service.commitStock(req);

        if (!res.successful()) {
            return ResponseEntity.badRequest()
                    .body(res);
        } else {
            return ResponseEntity.ok(res);
        }
    }
}
