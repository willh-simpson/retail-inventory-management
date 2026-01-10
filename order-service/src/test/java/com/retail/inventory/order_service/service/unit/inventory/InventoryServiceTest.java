package com.retail.inventory.order_service.service.unit.inventory;

import com.retail.inventory.order_service.application.service.inventory.InventoryService;
import com.retail.inventory.order_service.domain.model.document.inventory.InventorySnapshot;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.InventorySnapshotRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceTest {
    @Mock
    private InventorySnapshotRepository invRepo;
    @Mock
    private RestTemplateBuilder restBuilder;
    @Mock
    private RestTemplate rest;

    @InjectMocks
    private InventoryService service;

    @Test
    void getInventorySnapshot_success() {
        InventorySnapshot snapshot = new InventorySnapshot(
                "00589837",
                5,
                "aisle 1",
                Instant.now(),
                1L
        );

        when(invRepo.findByProductSku("00589837"))
                .thenReturn(Optional.of(snapshot));

        InventorySnapshot result = service.getInventoryByProductSku("00589837");

        assertThat(result).isSameAs(snapshot);
        verifyNoInteractions(rest);
    }
}
