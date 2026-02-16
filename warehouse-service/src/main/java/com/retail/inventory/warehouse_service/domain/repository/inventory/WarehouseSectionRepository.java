package com.retail.inventory.warehouse_service.domain.repository.inventory;

import com.retail.inventory.warehouse_service.domain.model.inventory.WarehouseSection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WarehouseSectionRepository extends JpaRepository<WarehouseSection, Long> {
    Optional<WarehouseSection> findByCode(String code);
    boolean existsByCode(String code);
}
