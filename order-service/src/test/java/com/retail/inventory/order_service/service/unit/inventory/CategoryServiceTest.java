package com.retail.inventory.order_service.service.unit.inventory;

import com.retail.inventory.order_service.application.service.inventory.CategoryService;
import com.retail.inventory.order_service.domain.model.document.inventory.CategorySnapshot;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.CategorySnapshotRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {
    @Mock
    private CategorySnapshotRepository catRepo;
    @Mock
    private RestTemplateBuilder restBuilder;
    @Mock
    private RestTemplate rest;

    @InjectMocks
    private CategoryService service;

    @Test
    void getCategorySnapshot_success() {
        CategorySnapshot snapshot = new CategorySnapshot(
                "cat",
                "test desc",
                1L
        );

        when(catRepo.findByName("cat"))
                .thenReturn(Optional.of(snapshot));

        CategorySnapshot result = service.getCategoryByName("cat");

        assertThat(result).isSameAs(snapshot);
        verifyNoInteractions(rest);
    }
}
