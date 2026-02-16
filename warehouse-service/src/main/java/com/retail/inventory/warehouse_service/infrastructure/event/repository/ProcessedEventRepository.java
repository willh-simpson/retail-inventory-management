package com.retail.inventory.warehouse_service.infrastructure.event.repository;

import com.retail.inventory.warehouse_service.infrastructure.event.model.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
    List<ProcessedEvent> findByAggregateKey(String aggregateKey);
}
