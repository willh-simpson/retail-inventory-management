package com.retail.inventory.warehouse_service.application.service.inventory;

import com.retail.inventory.warehouse_service.api.dto.request.inventory.AddInventoryRequest;
import com.retail.inventory.warehouse_service.api.dto.request.inventory.CreateInventoryItemRequest;
import com.retail.inventory.warehouse_service.application.exception.ItemNotFoundException;
import com.retail.inventory.warehouse_service.domain.model.inventory.InventoryItem;
import com.retail.inventory.warehouse_service.domain.model.inventory.WarehouseSection;
import com.retail.inventory.warehouse_service.domain.repository.inventory.InventoryRepository;
import com.retail.inventory.warehouse_service.domain.repository.inventory.WarehouseSectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RequiredArgsConstructor
@Service
public class InventoryService {
    private final InventoryRepository inventoryRepo;
    private final WarehouseSectionRepository warehouseSectionRepo;

    @Transactional
    public int deductInventory(String sku, int requestedQuantity) {
        // validating quantity first can reduce queries if the sku also fails validation
        if (requestedQuantity <= 0) {
            throw new IllegalArgumentException("Requested quantity must be greater than 0");
        }

        InventoryItem item = inventoryRepo.findBySku(sku)
                .orElseThrow(() ->
                        ItemNotFoundException.inventorySku(sku)
                );

        // TODO: validate sku based on status (TOS, seasonal, recall, discontinued, etc)

        int fulfilledQuantity = Math.min(item.getQuantity(), requestedQuantity);

        item.setQuantity(item.getQuantity() - fulfilledQuantity);
        item.update();
        inventoryRepo.save(item);

        return fulfilledQuantity;
    }

    @Transactional
    public InventoryItem addInventory(String sku, AddInventoryRequest req) {
        // validating quantity first can reduce queries if sku also fails validation
        if (req.quantity() <= 0) {
            throw new IllegalArgumentException("Requested quantity must be greater than 0");
        }

        InventoryItem item = inventoryRepo.findBySku(sku)
                .orElseThrow(() ->
                        ItemNotFoundException.inventorySku(sku)
                );

        item.setQuantity(item.getQuantity() + req.quantity());
        item.update();

        return inventoryRepo.save(item);
    }

    @Transactional
    public InventoryItem createInventoryItem(CreateInventoryItemRequest req) {
        if (req.quantity() < 0) {
            throw new IllegalArgumentException("Quantity cannot be less than 0");
        }

        if (inventoryRepo.existsBySku(req.sku())) {
            throw new IllegalArgumentException("Inventory item already exists with sku \"" + req.sku() + "\"");
        }

        WarehouseSection section = warehouseSectionRepo.findById(req.sectionId())
                .orElseThrow(() ->
                        ItemNotFoundException.warehouseSection(req.sectionId())
                );
        if (section.getParentSectionId() == null) {
            throw new IllegalArgumentException("Cannot add inventory to parent section \"" + section.getCode() + "\"");
        }

        return inventoryRepo.save(
                new InventoryItem(
                        req.sku(),
                        req.name(),
                        req.sectionId(),
                        req.quantity()
                )
        );
    }

    public InventoryItem getInventoryBySku(String sku) {
        return inventoryRepo.findBySku(sku)
                .orElseThrow(() ->
                        ItemNotFoundException.inventorySku(sku)
                );
    }

    public List<InventoryItem> getInventoryBySectionId(Long sectionId) {
        return inventoryRepo.findBySectionId(sectionId);
    }
}
