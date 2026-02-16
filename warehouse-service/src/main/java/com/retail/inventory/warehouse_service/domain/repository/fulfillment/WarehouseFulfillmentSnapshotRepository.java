package com.retail.inventory.warehouse_service.domain.repository.fulfillment;

import com.retail.inventory.warehouse_service.domain.model.fulfillment.WarehouseFulfillmentSnapshot;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface WarehouseFulfillmentSnapshotRepository extends MongoRepository<WarehouseFulfillmentSnapshot, String> {
    Optional<WarehouseFulfillmentSnapshot> findByStoreIdAndOrderDate(String storeId, LocalDate orderDate);
}
