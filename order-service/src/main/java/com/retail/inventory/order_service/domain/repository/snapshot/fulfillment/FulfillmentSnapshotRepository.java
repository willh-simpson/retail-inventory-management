package com.retail.inventory.order_service.domain.repository.snapshot.fulfillment;

import com.retail.inventory.order_service.domain.model.document.fulfillment.FulfillmentSnapshot;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FulfillmentSnapshotRepository extends MongoRepository<FulfillmentSnapshot, String> {
    List<FulfillmentSnapshot> findByOrderId(String orderId);
    // get snapshots in chronological order
    List<FulfillmentSnapshot> findByOrderIdOrderByTimestampDesc(String orderId);
}
