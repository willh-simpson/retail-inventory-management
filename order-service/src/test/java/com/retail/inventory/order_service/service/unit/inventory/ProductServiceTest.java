package com.retail.inventory.order_service.service.unit.inventory;

import com.retail.inventory.order_service.application.service.inventory.ProductService;
import com.retail.inventory.order_service.domain.model.document.inventory.ProductSnapshot;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.ProductSnapshotRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {
    @Mock
    private ProductSnapshotRepository proRepo;
    @Mock
    private RestTemplateBuilder restBuilder;
    @Mock
    private RestTemplate rest;

    @InjectMocks
    private ProductService service;

    @Test
    void getProductSnapshot_success() {
        ProductSnapshot snapshot = new ProductSnapshot(
                "00589837",
                "pro",
                "test desc",
                9.99,
                Map.of(
                        "category", "test category"
                ),
                1L
        );

        when(proRepo.findBySku("00589837"))
                .thenReturn(Optional.of(snapshot));

        ProductSnapshot result = service.getProductBySku("00589837");

        assertThat(result).isSameAs(snapshot);
        verifyNoInteractions(rest);
    }
}
