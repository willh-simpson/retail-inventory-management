package com.retail.inventory.catalog_service.domain.repository;

import com.retail.inventory.catalog_service.domain.model.catalog.CatalogItem;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.ActiveStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CatalogRepository extends MongoRepository<CatalogItem, String> {
    boolean existsByProductSku(String productSku);

    Optional<CatalogItem> findByProductSku(String productSku);

    List<CatalogItem> findByCategoryId(String categoryId, Pageable pageable);
    List<CatalogItem> findByCategoryPathContaining(String categoryId, Pageable pageable);
    List<CatalogItem> findByStatus_Status(ActiveStatus status, Pageable pageable);
    List<CatalogItem> findByAvailableQuantityGreaterThan(int quantity, Pageable pageable);
    List<CatalogItem> findByCategoryPathContainingAndStatus_Status(
            String categoryId,
            ActiveStatus status,
            Pageable pageable
    );
    List<CatalogItem> findByCategoryPathContainingAndStatus_StatusAndAvailableQuantityGreaterThan(
            String categoryId,
            ActiveStatus status,
            int quantity,
            Pageable pageable
    );
    List<CatalogItem> findByStatus_StatusAndAvailableQuantityGreaterThan(
            ActiveStatus status,
            int quantity,
            Pageable pageable
    );
}
