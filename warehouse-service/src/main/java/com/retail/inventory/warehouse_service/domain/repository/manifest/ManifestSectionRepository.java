package com.retail.inventory.warehouse_service.domain.repository.manifest;

import com.retail.inventory.warehouse_service.domain.model.manifest.ManifestSection;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ManifestSectionRepository extends MongoRepository<ManifestSection, String> {
    Optional<ManifestSection> findByStoreIdAndSectionCodeAndOrderDate(
            String storeId,
            String sectionCode,
            LocalDate orderDate
    );

    List<ManifestSection> findByStoreIdAndOrderDateAndStatus(
            String storeId,
            LocalDate orderDate,
            ManifestSection.Status status
    );

    boolean existsBySectionCode(String sectionCode);
}
