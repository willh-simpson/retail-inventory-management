package com.retail.inventory.warehouse_service.application.service.inventory;

import com.retail.inventory.warehouse_service.api.dto.request.inventory.CreateWarehouseSectionRequest;
import com.retail.inventory.warehouse_service.application.exception.ItemNotFoundException;
import com.retail.inventory.warehouse_service.domain.model.inventory.WarehouseSection;
import com.retail.inventory.warehouse_service.domain.repository.inventory.WarehouseSectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class WarehouseSectionService {
    private final WarehouseSectionRepository sectionRepo;

    public WarehouseSection getWarehouseSection(String sectionCode) {
        return sectionRepo.findByCode(sectionCode)
                .orElseThrow(() ->
                        ItemNotFoundException.warehouseSection(sectionCode)
                );
    }

    @Transactional
    public WarehouseSection createWarehouseSection(CreateWarehouseSectionRequest req) {
        if (sectionRepo.existsByCode(req.code())) {
            throw new IllegalArgumentException("Warehouse section already exists with code \"" + req.code() + "\"");
        }

        return sectionRepo.save(
                new WarehouseSection(
                        req.name(),
                        req.code(),
                        req.parentSectionId()
                )
        );
    }
}
