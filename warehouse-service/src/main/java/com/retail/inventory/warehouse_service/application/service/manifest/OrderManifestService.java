package com.retail.inventory.warehouse_service.application.service.manifest;

import com.retail.inventory.warehouse_service.application.exception.ItemNotFoundException;
import com.retail.inventory.warehouse_service.domain.model.manifest.ManifestSection;
import com.retail.inventory.warehouse_service.domain.model.manifest.OrderManifest;
import com.retail.inventory.warehouse_service.domain.repository.manifest.ManifestSectionRepository;
import com.retail.inventory.warehouse_service.domain.repository.manifest.OrderManifestRepository;

import com.retail.inventory.warehouse_service.infrastructure.messaging.producer.manifest.OrderManifestSubmittedEventProducer;
import com.retail.inventory.warehouse_service.infrastructure.model.manifest.OrderManifestSubmittedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@RequiredArgsConstructor
@Service
public class OrderManifestService {
    private final OrderManifestRepository orderManifestRepo;
    private final ManifestSectionRepository manifestSectionRepo;

    private final OrderManifestSubmittedEventProducer manifestSubmittedEventProducer;

    @Transactional
    public OrderManifest submitOrder(String storeId, LocalDate orderDate) {
        List<ManifestSection> approvedSections = manifestSectionRepo.findByStoreIdAndOrderDateAndStatus(
                storeId,
                orderDate,
                ManifestSection.Status.APPROVED
        );

        if (approvedSections.isEmpty()) {
            throw new IllegalStateException("No approved sections");
        }

        OrderManifest manifest = orderManifestRepo.save(
                new OrderManifest(
                        storeId,
                        orderDate,
                        approvedSections
                                .stream()
                                .map(section ->
                                        new OrderManifest.Section(
                                                section.getSectionCode(),
                                                section.getItems()
                                                        .stream()
                                                        .map(item ->
                                                                new OrderManifest.LineItem(
                                                                        item.getSku(),
                                                                        item.getQuantity()
                                                                )
                                                        )
                                                        .toList()
                                        )
                                )
                                .toList()
                )
        );

        manifestSubmittedEventProducer.publish(OrderManifestSubmittedEvent.fromManifest(manifest));

        return manifest;
    }

    public OrderManifest getOrderManifest(String manifestId) {
        return orderManifestRepo.findById(manifestId)
                .orElseThrow(() ->
                        ItemNotFoundException.orderManifest(manifestId)
                );
    }

    public OrderManifest getOrderManifest(String storeId, LocalDate orderDate){
        return orderManifestRepo.findByStoreIdAndOrderDate(storeId, orderDate)
                .orElseThrow(() ->
                        ItemNotFoundException.orderManifest(storeId, orderDate)
                );
    }
}
