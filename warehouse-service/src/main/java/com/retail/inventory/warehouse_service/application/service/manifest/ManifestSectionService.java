package com.retail.inventory.warehouse_service.application.service.manifest;

import com.retail.inventory.warehouse_service.api.dto.request.manifest.CreateManifestSectionRequest;
import com.retail.inventory.warehouse_service.api.dto.request.manifest.UpdateManifestSectionRequest;
import com.retail.inventory.warehouse_service.application.exception.ItemNotFoundException;
import com.retail.inventory.warehouse_service.domain.model.manifest.ManifestSection;
import com.retail.inventory.warehouse_service.domain.repository.manifest.ManifestSectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class ManifestSectionService {
    private final ManifestSectionRepository manifestSectionRepo;

    @Transactional
    public ManifestSection createManifestSection(CreateManifestSectionRequest req) {
        if (manifestSectionRepo.existsBySectionCode(req.sectionCode())) {
            throw new IllegalStateException("Warehouse section already exists with code \"" + req.sectionCode() + "\"");
        }

        return manifestSectionRepo.save(
                new ManifestSection(
                        req.storeId(),
                        req.orderDate(),
                        req.sectionCode(),
                        req.items()
                                .stream()
                                .map(item ->
                                        new ManifestSection.LineItem(
                                                item.sku(),
                                                item.quantity()
                                        )
                                )
                                .toList(),
                        req.createdByUserId(),
                        req.createdByUserRole()
                )
        );
    }

    @Transactional
    public ManifestSection updateManifestSection(String manifestSectionId, UpdateManifestSectionRequest req) {
        ManifestSection manifest = manifestSectionRepo.findById(manifestSectionId)
                .orElseThrow(() ->
                        ItemNotFoundException.manifestSection(manifestSectionId)
                );

        manifest.setItems(
                req.items()
                        .stream()
                        .map(item ->
                                new ManifestSection.LineItem(
                                        item.sku(),
                                        item.quantity()
                                )
                        )
                        .toList()
        );

        return manifestSectionRepo.save(manifest);
    }

    @Transactional
    public ManifestSection completeManifestSection(String manifestSectionId) {
        ManifestSection manifest = manifestSectionRepo.findById(manifestSectionId)
                .orElseThrow(() ->
                        ItemNotFoundException.manifestSection(manifestSectionId)
                );

        if (manifest.getStatus() == ManifestSection.Status.COMPLETE) {
            throw new IllegalStateException("Manifest section is already completed");
        } else if (manifest.getStatus() == ManifestSection.Status.APPROVED) {
            throw new IllegalStateException("Manifest section is already approved");
        }

        manifest.complete();

        return manifestSectionRepo.save(manifest);
    }

    @Transactional
    public ManifestSection approveManifestSection(String manifestSectionId, String managerId) {
        ManifestSection manifest = manifestSectionRepo.findById(manifestSectionId)
                .orElseThrow(() ->
                        ItemNotFoundException.manifestSection(manifestSectionId)
                );

        if (manifest.getStatus() != ManifestSection.Status.COMPLETE) {
            throw new IllegalStateException("Manifest must have status \"" + ManifestSection.Status.COMPLETE + "\"");
        }

        manifest.approve(managerId);

        return manifestSectionRepo.save(manifest);
    }
}
