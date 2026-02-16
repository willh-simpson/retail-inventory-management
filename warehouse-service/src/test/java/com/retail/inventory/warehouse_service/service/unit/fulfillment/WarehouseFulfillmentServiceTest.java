package com.retail.inventory.warehouse_service.service.unit.fulfillment;

import com.retail.inventory.warehouse_service.application.service.fulfillment.WarehouseFulfillmentService;
import com.retail.inventory.warehouse_service.application.service.inventory.InventoryService;
import com.retail.inventory.warehouse_service.domain.model.manifest.OrderManifest;
import com.retail.inventory.warehouse_service.domain.model.fulfillment.WarehouseFulfillmentSnapshot;
import com.retail.inventory.warehouse_service.domain.repository.manifest.OrderManifestRepository;
import com.retail.inventory.warehouse_service.domain.repository.fulfillment.WarehouseFulfillmentSnapshotRepository;
import com.retail.inventory.warehouse_service.infrastructure.messaging.producer.fulfillment.WarehouseFulfillmentCompletedEventProducer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class WarehouseFulfillmentServiceTest {
    @Mock
    private WarehouseFulfillmentSnapshotRepository fulfillmentRepo;
    @Mock
    private OrderManifestRepository manifestRepo;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private WarehouseFulfillmentCompletedEventProducer fulfillmentCompletedEventProducer;

    @InjectMocks
    private WarehouseFulfillmentService fulfillmentService;

    private final LocalDate today = LocalDate.now(); // make sure the date doesn't manage to change while the test is running

    @Test
    void fulfillOrder_success() {
        OrderManifest manifest = new OrderManifest(
                "store-1",
                today,
                List.of()
        );

        when(manifestRepo.findById(anyString()))
                .thenReturn(Optional.of(manifest));

        when(fulfillmentRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        WarehouseFulfillmentSnapshot fulfillmentSnapshot = fulfillmentService.fulfillOrder("manifest-1");

        assertThat(fulfillmentSnapshot.getStoreId()).isEqualTo("store-1");
        assertThat(fulfillmentSnapshot.getOrderDate()).isEqualTo(manifest.getOrderDate());
        assertThat(fulfillmentSnapshot.isDelivered()).isFalse();

        verify(fulfillmentCompletedEventProducer, times(1)).publish(any());
    }

    @Test
    void markDelivered_success() {
        WarehouseFulfillmentSnapshot fulfillmentSnapshot = new WarehouseFulfillmentSnapshot(
                "store-1",
                today,
                List.of()
        );

        when(fulfillmentRepo.findById(anyString()))
                .thenReturn(Optional.of(fulfillmentSnapshot));

        when(fulfillmentRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        WarehouseFulfillmentSnapshot deliveredSnapshot = fulfillmentService.markDelivered("snapshot-1");

        assertThat(deliveredSnapshot.isDelivered()).isTrue();

        verify(fulfillmentRepo).save(fulfillmentSnapshot);
    }
}
