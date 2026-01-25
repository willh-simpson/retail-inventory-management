package com.retail.inventory.inventory_service.infrastructure.event.repository;

import com.retail.inventory.inventory_service.infrastructure.event.model.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

@Repository
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
    boolean existsById(@NonNull String eventId);
}
