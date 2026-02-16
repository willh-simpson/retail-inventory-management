package com.retail.inventory.warehouse_service.api.controller.inventory;

import com.retail.inventory.warehouse_service.api.dto.request.inventory.CreateWarehouseSectionRequest;
import com.retail.inventory.warehouse_service.api.dto.response.inventory.WarehouseSectionResponse;
import com.retail.inventory.warehouse_service.application.service.inventory.WarehouseSectionService;
import com.retail.inventory.warehouse_service.domain.model.inventory.WarehouseSection;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/warehouse/sections")
public class WarehouseSectionController {
    private final WarehouseSectionService sectionService;

    @PostMapping
    public ResponseEntity<WarehouseSectionResponse> createWarehouseSection(@RequestBody CreateWarehouseSectionRequest req) {
        WarehouseSection section = sectionService.createWarehouseSection(req);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(WarehouseSectionResponse.fromEntity(section));
    }

    @GetMapping("/{section_code}")
    public ResponseEntity<WarehouseSectionResponse> getWarehouseSection(@PathVariable("section_code") String sectionCode) {
        WarehouseSection section = sectionService.getWarehouseSection(sectionCode);

        return ResponseEntity.ok(WarehouseSectionResponse.fromEntity(section));
    }
}
