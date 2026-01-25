package com.retail.inventory.catalog_service.application.service;

import com.retail.inventory.catalog_service.api.dto.request.CatalogItemRequest;
import com.retail.inventory.catalog_service.application.exception.ItemNotFoundException;
import com.retail.inventory.catalog_service.domain.model.catalog.CatalogItem;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.ActiveStatus;
import com.retail.inventory.catalog_service.domain.repository.CatalogRepository;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.InventorySnapshot;
import com.retail.inventory.catalog_service.infrastructure.model.inventory.ProductSnapshot;
import com.retail.inventory.catalog_service.util.SlugUtils;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@Service
public class CatalogService {
    private final CatalogRepository catalogRepo;
    private final CategoryService categoryService;

    private CatalogItem fromCatalogItemRequest(CatalogItemRequest req) {
        return new CatalogItem(
                req.productSku(),
                req.name(),
                req.description(),
                req.location(),
                req.price(),
                req.availableQuantity(),
                req.reservedQuantity(),
                req.categoryId()
        );
    }

    @Transactional
    public CatalogItem initializeItem(InventorySnapshot inventorySnapshot) {
        CatalogItem item = new CatalogItem(inventorySnapshot);

        return catalogRepo.save(item);
    }

    @Transactional
    public CatalogItem initializeItem(ProductSnapshot productSnapshot) {
        CatalogItem item = new CatalogItem(productSnapshot);
        item.setCategoryPath(categoryService.findPath(item.getCategoryId()));

        return catalogRepo.save(item);
    }

    @Transactional
    public CatalogItem applyInventorySnapshotToItem(CatalogItem item, InventorySnapshot inventorySnapshot) {
        item.applyInventorySnapshot(inventorySnapshot);

        item.reconcileAfterInventoryEvent();
        item.updateProjectionIfNeeded();

        return catalogRepo.save(item);
    }

    @Transactional
    public CatalogItem applyProductSnapshotToItem(CatalogItem item, ProductSnapshot productSnapshot) {
        String categoryId = SlugUtils.slugify(productSnapshot.attributes().get("category").toString());
        if (!item.getCategoryId().equals(categoryId)) {
            item.setCategoryId(categoryId);
            item.setCategoryPath(categoryService.findPath(categoryId));
        }

        item.applyProductSnapshot(productSnapshot);

        item.reconcileAfterProductEvent();
        item.updateProjectionIfNeeded();

        return catalogRepo.save(item);
    }

    @Transactional(readOnly = true)
    public List<CatalogItem> searchCatalog(
            String categoryId,
            boolean includeSubcategories,
            boolean activeOnly,
            boolean availableOnly,
            int page,
            int size,
            String sort,
            String sortDirection
    ) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        sortDirection.equalsIgnoreCase("asc")
                                ? Sort.Direction.ASC
                                : Sort.Direction.DESC,
                        sort
                )
        );

        // no filters should return full catalog
        if (categoryId == null && !activeOnly && !availableOnly) {
            return catalogRepo.findAll(pageable).getContent();
        }

        // category-based
        if (categoryId != null) {
            if (includeSubcategories) {
                if (activeOnly && availableOnly) {
                    return catalogRepo.findByCategoryPathContainingAndStatus_StatusAndAvailableQuantityGreaterThan(
                            categoryId,
                            ActiveStatus.ACTIVE,
                            0,
                            pageable
                    );
                }

                if (activeOnly) {
                    return catalogRepo.findByCategoryPathContainingAndStatus_Status(
                            categoryId,
                            ActiveStatus.ACTIVE,
                            pageable
                    );
                }

                return catalogRepo.findByCategoryPathContaining(categoryId, pageable);
            } else {
                return catalogRepo.findByCategoryId(categoryId, pageable);
            }
        }

        // non-category-based
        if (activeOnly && availableOnly) {
            return catalogRepo.findByStatus_StatusAndAvailableQuantityGreaterThan(
                    ActiveStatus.ACTIVE,
                    0,
                    pageable
            );
        }

        if (activeOnly) {
            return catalogRepo.findByStatus_Status(ActiveStatus.ACTIVE, pageable);
        }

        return catalogRepo.findByAvailableQuantityGreaterThan(0, pageable);
    }

    public CatalogItem getCatalogItem(String productSku) {
        return catalogRepo
                .findByProductSku(productSku)
                .orElseThrow(() ->
                        new ItemNotFoundException(
                                ItemNotFoundException.PRODUCT_SKU,
                                productSku
                        )
                );
    }

    @Transactional
    public CatalogItem addCatalogItem(CatalogItemRequest req) {
        CatalogItem item = fromCatalogItemRequest(req);
        item.setCategoryPath(new ArrayList<>(categoryService.findPath(item.getCategoryId())));

        return catalogRepo.save(item);
    }
}
