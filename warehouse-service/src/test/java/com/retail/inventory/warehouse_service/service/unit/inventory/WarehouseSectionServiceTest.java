package com.retail.inventory.warehouse_service.service.unit.inventory;

import com.retail.inventory.warehouse_service.api.dto.request.inventory.CreateWarehouseSectionRequest;
import com.retail.inventory.warehouse_service.application.service.inventory.WarehouseSectionService;
import com.retail.inventory.warehouse_service.domain.model.inventory.WarehouseSection;
import com.retail.inventory.warehouse_service.domain.repository.inventory.WarehouseSectionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class WarehouseSectionServiceTest {
    @Mock
    private WarehouseSectionRepository sectionRepo;

    @InjectMocks
    private WarehouseSectionService sectionService;

    @Test
    void createWarehouseSection_success() {
        CreateWarehouseSectionRequest req = new CreateWarehouseSectionRequest(
                "section 1",
                "section_1",
                null
        );

        when(sectionRepo.existsByCode(anyString()))
                .thenReturn(false);
        when(sectionRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        WarehouseSection createdSection = sectionService.createWarehouseSection(req);

        assertThat(createdSection.getName()).isEqualTo("section 1");
        assertThat(createdSection.getCode()).isEqualTo("section_1");
        assertThat(createdSection.getParentSectionId()).isNull();

        verify(sectionRepo).save(any());
    }
}
