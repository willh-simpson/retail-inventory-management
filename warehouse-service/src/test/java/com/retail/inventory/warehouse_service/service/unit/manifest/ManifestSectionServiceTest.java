package com.retail.inventory.warehouse_service.service.unit.manifest;

import com.retail.inventory.warehouse_service.api.dto.request.manifest.CreateManifestSectionRequest;
import com.retail.inventory.warehouse_service.api.dto.request.manifest.UpdateManifestSectionRequest;
import com.retail.inventory.warehouse_service.application.service.manifest.ManifestSectionService;
import com.retail.inventory.warehouse_service.domain.model.manifest.ManifestSection;
import com.retail.inventory.warehouse_service.domain.model.metadata.UserRole;
import com.retail.inventory.warehouse_service.domain.repository.manifest.ManifestSectionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ManifestSectionServiceTest {
    @Mock
    private ManifestSectionRepository sectionRepo;

    @InjectMocks
    private ManifestSectionService sectionService;

    @Test
    void createManifestSection_success() {
        CreateManifestSectionRequest req = new CreateManifestSectionRequest(
                "store-1",
                LocalDate.now(),
                "section_1",
                List.of(),
                "user-1",
                UserRole.EMPLOYEE
        );

        when(sectionRepo.existsBySectionCode("section_1"))
                .thenReturn(false);
        when(sectionRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        ManifestSection createdManifestSection = sectionService.createManifestSection(req);

        assertThat(createdManifestSection.getStoreId()).isEqualTo("store-1");
        assertThat(createdManifestSection.getSectionCode()).isEqualTo("section_1");
        assertThat(createdManifestSection.getStatus()).isEqualTo(ManifestSection.Status.IN_PROGRESS);

        verify(sectionRepo).save(any());
    }

    @Test
    void updateManifestSection_success() {
        ManifestSection manifestSection = new ManifestSection(
                "store-1",
                LocalDate.now(),
                "section_1",
                List.of(),
                "user-1",
                UserRole.EMPLOYEE
        );
        UpdateManifestSectionRequest req = new UpdateManifestSectionRequest(
                List.of(
                        new UpdateManifestSectionRequest.LineItem(
                                "00010001",
                                5
                        )
                )
        );

        when(sectionRepo.findById(anyString()))
                .thenReturn(Optional.of(manifestSection));
        when(sectionRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        ManifestSection updatedManifestSection = sectionService.updateManifestSection("manifest-1", req);

        assertThat(updatedManifestSection.getItems()).hasSize(1);
        assertThat(updatedManifestSection.getItems().get(0).getSku()).isEqualTo("00010001");
        assertThat(updatedManifestSection.getItems().get(0).getQuantity()).isEqualTo(5);

        verify(sectionRepo).save(any());
    }

    @Test
    void completeManifestSection_success() {
        ManifestSection manifestSection = new ManifestSection(
                "store-1",
                LocalDate.now(),
                "section_1",
                List.of(),
                "user-1",
                UserRole.EMPLOYEE
        );

        when(sectionRepo.findById(anyString()))
                .thenReturn(Optional.of(manifestSection));
        when(sectionRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        ManifestSection completedManifestSection = sectionService.completeManifestSection("manifest-1");

        assertThat(completedManifestSection.getStatus()).isEqualTo(ManifestSection.Status.COMPLETE);
    }

    @Test
    void approveManifestSection_success() {
        ManifestSection manifestSection = new ManifestSection(
                "store-1",
                LocalDate.now(),
                "section_1",
                List.of(),
                "user-1",
                UserRole.EMPLOYEE
        );
        manifestSection.complete();

        when(sectionRepo.findById(anyString()))
                .thenReturn(Optional.of(manifestSection));
        when(sectionRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        ManifestSection approvedManifestSection = sectionService.approveManifestSection("manifest-1", "manager-1");

        assertThat(approvedManifestSection.getStatus()).isEqualTo(ManifestSection.Status.APPROVED);
    }
}
