package com.retail.inventory.order_service.domain.repository.event;

import com.retail.inventory.order_service.domain.model.event.OutboxEvent;
import com.retail.inventory.order_service.domain.model.event.OutboxStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {
    // page of NEW events ordered by createdAt
    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxStatus status, Pageable pageable);

    @Modifying
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = 'PUBLISHED'
        WHERE e.id = :id
    """)
    void markPublished(Long id);

    @Modifying
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = 'FAILED'
        WHERE e.id = :id
    """)
    void markFailed(Long id);
}
