package com.retail.inventory.warehouse_service.application.service.fulfillment;

import com.retail.inventory.warehouse_service.api.dto.request.fulfillment.GetWarehouseFulfillmentSnapshotRequest;
import com.retail.inventory.warehouse_service.application.exception.ItemNotFoundException;
import com.retail.inventory.warehouse_service.application.service.inventory.InventoryService;
import com.retail.inventory.warehouse_service.domain.model.manifest.OrderManifest;
import com.retail.inventory.warehouse_service.domain.model.fulfillment.WarehouseFulfillmentSnapshot;
import com.retail.inventory.warehouse_service.domain.repository.manifest.OrderManifestRepository;
import com.retail.inventory.warehouse_service.domain.repository.fulfillment.WarehouseFulfillmentSnapshotRepository;
import com.retail.inventory.warehouse_service.infrastructure.messaging.producer.fulfillment.WarehouseFulfillmentCompletedEventProducer;
import com.retail.inventory.warehouse_service.infrastructure.model.fulfillment.WarehouseFulfillmentCompletedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@Service
public class WarehouseFulfillmentService {
    private final WarehouseFulfillmentSnapshotRepository fulfillmentRepo;
    private final OrderManifestRepository orderManifestRepo;
    private final InventoryService inventoryService;

    private final WarehouseFulfillmentCompletedEventProducer fulfillmentCompletedEventProducer;

    public WarehouseFulfillmentSnapshot getFulfillmentSnapshotByStoreIdAndOrderDate(GetWarehouseFulfillmentSnapshotRequest req) {
        return fulfillmentRepo.findByStoreIdAndOrderDate(req.storeId(), req.orderDate())
                .orElseThrow(() ->
                        ItemNotFoundException.fulfillmentSnapshot(req.storeId(), req.orderDate())
                );
    }

    public WarehouseFulfillmentSnapshot fulfillOrder(String orderManifestId) {
        OrderManifest manifest = orderManifestRepo.findById(orderManifestId)
                .orElseThrow(() ->
                        ItemNotFoundException.orderManifest(orderManifestId)
                );

        List<WarehouseFulfillmentSnapshot.Section> fulfilledSections = new ArrayList<>();

        for (OrderManifest.Section manifestSection : manifest.getSections()) {
            fulfilledSections.add(fulfillSection(manifestSection));
        }

        WarehouseFulfillmentSnapshot snapshot = fulfillmentRepo.save(
                new WarehouseFulfillmentSnapshot(
                        manifest.getStoreId(),
                        manifest.getOrderDate(),
                        fulfilledSections
                )
        );

        fulfillmentCompletedEventProducer.publish(WarehouseFulfillmentCompletedEvent.fromSnapshot(snapshot));

        return snapshot;
    }

    public WarehouseFulfillmentSnapshot markDelivered(String snapshotId) {
        WarehouseFulfillmentSnapshot snapshot = fulfillmentRepo.findById(snapshotId)
                .orElseThrow(() ->
                        ItemNotFoundException.fulfillmentSnapshot(snapshotId)
                );

        snapshot.setStatus(WarehouseFulfillmentSnapshot.Status.DELIVERED);

        return fulfillmentRepo.save(snapshot);
    }

    private WarehouseFulfillmentSnapshot.Section fulfillSection(OrderManifest.Section manifestSection) {
        List<WarehouseFulfillmentSnapshot.LineItem> fulfillmentItems = new ArrayList<>();
        List<WarehouseFulfillmentSnapshot.ItemMetadata> itemMetadata = new ArrayList<>();

        for (OrderManifest.LineItem manifestItem : manifestSection.getItems()) {
            try {
                int fulfilledQuantity = inventoryService.deductInventory(manifestItem.getSku(), manifestItem.getRequestedQuantity());

                fulfillmentItems.add(
                        new WarehouseFulfillmentSnapshot.LineItem(
                                manifestItem.getSku(),
                                manifestItem.getRequestedQuantity(),
                                fulfilledQuantity
                        )
                );
            } catch (ItemNotFoundException ex) {
                itemMetadata.add(
                        new WarehouseFulfillmentSnapshot.ItemMetadata(
                                manifestItem.getSku(),
                                WarehouseFulfillmentSnapshot.ItemMetadata.ItemStatus.DOES_NOT_EXIST,
                                ex.getMessage()
                        )
                );
            } catch (IllegalArgumentException ex) {
                itemMetadata.add(
                        new WarehouseFulfillmentSnapshot.ItemMetadata(
                                manifestItem.getSku(),
                                WarehouseFulfillmentSnapshot.ItemMetadata.ItemStatus.MALFORMED_REQUEST,
                                ex.getMessage()
                        )
                );
            }
        }

        return new WarehouseFulfillmentSnapshot.Section(
                manifestSection.getSectionCode(),
                fulfillmentItems,
                itemMetadata
        );
    }
}
