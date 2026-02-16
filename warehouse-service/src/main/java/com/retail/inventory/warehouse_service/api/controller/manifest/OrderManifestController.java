package com.retail.inventory.warehouse_service.api.controller.manifest;

import com.retail.inventory.warehouse_service.api.dto.response.manifest.OrderManifestResponse;
import com.retail.inventory.warehouse_service.application.service.manifest.OrderManifestService;
import com.retail.inventory.warehouse_service.domain.model.manifest.OrderManifest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/warehouse/manifests")
public class OrderManifestController {
    private final OrderManifestService manifestService;

    @PostMapping("/submit")
    public ResponseEntity<OrderManifestResponse> submitOrder(
            @RequestParam String storeId,
            @RequestParam LocalDate orderDate
    ) {
        OrderManifest manifest = manifestService.submitOrder(storeId, orderDate);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(OrderManifestResponse.fromEntity(manifest));
    }

    @GetMapping("/{manifest_id}")
    public ResponseEntity<OrderManifestResponse> getOrderManifest(@PathVariable("manifest_id") String manifestId) {
        OrderManifest manifest = manifestService.getOrderManifest(manifestId);

        return ResponseEntity.ok(OrderManifestResponse.fromEntity(manifest));
    }
}
