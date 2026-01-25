package com.retail.inventory.order_service.infrastructure.event.repository;

import com.retail.inventory.order_service.infrastructure.event.model.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
}
