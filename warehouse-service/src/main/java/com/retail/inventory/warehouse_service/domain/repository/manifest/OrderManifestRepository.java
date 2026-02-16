package com.retail.inventory.warehouse_service.domain.repository.manifest;

import com.retail.inventory.warehouse_service.domain.model.manifest.OrderManifest;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface OrderManifestRepository extends MongoRepository<OrderManifest, String> {
    Optional<OrderManifest> findByStoreIdAndOrderDate(String storeId, LocalDate orderDate);
}
