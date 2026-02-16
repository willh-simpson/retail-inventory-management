package com.retail.inventory.warehouse_service.service.unit.inventory;

import com.retail.inventory.warehouse_service.api.dto.request.inventory.AddInventoryRequest;
import com.retail.inventory.warehouse_service.api.dto.request.inventory.CreateInventoryItemRequest;
import com.retail.inventory.warehouse_service.application.service.inventory.InventoryService;
import com.retail.inventory.warehouse_service.domain.model.inventory.InventoryItem;
import com.retail.inventory.warehouse_service.domain.model.inventory.WarehouseSection;
import com.retail.inventory.warehouse_service.domain.repository.inventory.InventoryRepository;
import com.retail.inventory.warehouse_service.domain.repository.inventory.WarehouseSectionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceTest {
    @Mock
    private InventoryRepository inventoryRepo;
    @Mock
    private WarehouseSectionRepository sectionRepo;

    @InjectMocks
    private InventoryService inventoryService;

    @Test
    void deductInventory_success() {
        InventoryItem item = new InventoryItem(
                "00010001",
                "test",
                1L,
                5
        );

        when(inventoryRepo.findBySku("00010001"))
                .thenReturn(Optional.of(item));
        when(inventoryRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        int newQuantity = inventoryService.deductInventory("00010001", 4);

        assertThat(newQuantity).isEqualTo(4);

        verify(inventoryRepo).save(any());
    }

    @Test
    void addInventory_success() {
        InventoryItem item = new InventoryItem(
                "00010001",
                "test",
                1L,
                5
        );
        AddInventoryRequest req = new AddInventoryRequest(
                5
        );

        when(inventoryRepo.findBySku("00010001"))
                .thenReturn(Optional.of(item));
        when(inventoryRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        InventoryItem updatedItem = inventoryService.addInventory("00010001", req);

        assertThat(updatedItem.getSku()).isEqualTo("00010001");
        assertThat(updatedItem.getQuantity()).isEqualTo(10);

        verify(inventoryRepo).save(any());
    }

    @Test
    void createInventoryItem_success() {
        CreateInventoryItemRequest req = new CreateInventoryItemRequest(
                "00010001",
                "test",
                1L,
                5
        );
        WarehouseSection section = new WarehouseSection(
                "section 1",
                "section_1",
                2L
        );

        when(inventoryRepo.existsBySku("00010001"))
                .thenReturn(false);
        when(sectionRepo.findById(anyLong()))
                .thenReturn(Optional.of(section));
        when(inventoryRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        InventoryItem createdItem = inventoryService.createInventoryItem(req);

        assertThat(createdItem.getSku()).isEqualTo("00010001");
        assertThat(createdItem.getQuantity()).isEqualTo(5);

        verify(inventoryRepo).save(any());
    }
}
