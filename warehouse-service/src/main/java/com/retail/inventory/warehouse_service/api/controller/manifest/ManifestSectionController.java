package com.retail.inventory.warehouse_service.api.controller.manifest;

import com.retail.inventory.warehouse_service.api.dto.request.manifest.CreateManifestSectionRequest;
import com.retail.inventory.warehouse_service.api.dto.request.manifest.UpdateManifestSectionRequest;
import com.retail.inventory.warehouse_service.api.dto.response.manifest.ManifestSectionResponse;
import com.retail.inventory.warehouse_service.application.service.manifest.ManifestSectionService;
import com.retail.inventory.warehouse_service.domain.model.manifest.ManifestSection;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/warehouse/manifests/sections")
public class ManifestSectionController {
    private final ManifestSectionService manifestSectionService;

    @PostMapping
    public ResponseEntity<ManifestSectionResponse> createManifestSection(@RequestBody CreateManifestSectionRequest req) {
        ManifestSection manifestSection = manifestSectionService.createManifestSection(req);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ManifestSectionResponse.fromEntity(manifestSection));
    }

    @PutMapping("/{manifest_section_id}/update")
    public ResponseEntity<ManifestSectionResponse> updateManifestSection(
            @PathVariable("manifest_section_id") String manifestSectionId,
            @RequestBody UpdateManifestSectionRequest req
    ) {
        ManifestSection manifestSection = manifestSectionService.updateManifestSection(manifestSectionId, req);

        return ResponseEntity.ok(ManifestSectionResponse.fromEntity(manifestSection));
    }

    @PutMapping("/{manifest_section_id}/complete")
    public ResponseEntity<ManifestSectionResponse> completeManifestSection(@PathVariable("manifest_section_id") String manifestSectionId) {
        ManifestSection manifestSection = manifestSectionService.completeManifestSection(manifestSectionId);

        return ResponseEntity.ok(ManifestSectionResponse.fromEntity(manifestSection));
    }

    @PutMapping("/{manifest_section_id}/approve")
    public ResponseEntity<ManifestSectionResponse> approveManifestSection(
            @PathVariable("manifest_section_id") String manifestSectionId,
            @RequestParam String managerId
    ) {
        ManifestSection manifestSection = manifestSectionService.approveManifestSection(manifestSectionId, managerId);

        return ResponseEntity.ok(ManifestSectionResponse.fromEntity(manifestSection));
    }
}
