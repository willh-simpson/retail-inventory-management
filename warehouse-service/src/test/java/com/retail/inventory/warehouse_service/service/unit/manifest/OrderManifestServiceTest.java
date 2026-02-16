package com.retail.inventory.warehouse_service.service.unit.manifest;

import com.retail.inventory.warehouse_service.application.service.manifest.OrderManifestService;
import com.retail.inventory.warehouse_service.domain.model.manifest.ManifestSection;
import com.retail.inventory.warehouse_service.domain.model.manifest.OrderManifest;
import com.retail.inventory.warehouse_service.domain.model.metadata.UserRole;
import com.retail.inventory.warehouse_service.domain.repository.manifest.ManifestSectionRepository;
import com.retail.inventory.warehouse_service.domain.repository.manifest.OrderManifestRepository;
import com.retail.inventory.warehouse_service.infrastructure.messaging.producer.manifest.OrderManifestSubmittedEventProducer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderManifestServiceTest {
    @Mock
    private OrderManifestRepository orderManifestRepo;
    @Mock
    private ManifestSectionRepository manifestSectionRepo;
    @Mock
    private OrderManifestSubmittedEventProducer manifestSubmittedEventProducer;

    @InjectMocks
    private OrderManifestService orderManifestService;

    @Test
    void submitOrder_success() {
        ManifestSection section = new ManifestSection(
                "store-1",
                LocalDate.now(),
                "section_1",
                List.of(),
                "user-1",
                UserRole.EMPLOYEE
        );
        section.approve("manager-1");

        List<ManifestSection> sections = new ArrayList<>();
        sections.add(section);

        OrderManifest manifest = new OrderManifest(
                "store-1",
                LocalDate.now(),
                sections
                        .stream()
                        .map(s ->
                                new OrderManifest.Section(
                                        "section_1",
                                        List.of()
                                )
                        )
                        .toList()
        );

        when(manifestSectionRepo.findByStoreIdAndOrderDateAndStatus(anyString(), any(), any()))
                .thenReturn(sections);

        when(orderManifestRepo.save(any()))
                .thenReturn(manifest);

        OrderManifest submittedManifest = orderManifestService.submitOrder("store-1", LocalDate.now());

        assertThat(submittedManifest.getStoreId()).isEqualTo("store-1");
        assertThat(submittedManifest.getSections()).hasSize(1);
        assertThat(submittedManifest.getSections().get(0).getSectionCode()).isEqualTo("section_1");

        verify(manifestSubmittedEventProducer, times(1)).publish(any());
    }
}
