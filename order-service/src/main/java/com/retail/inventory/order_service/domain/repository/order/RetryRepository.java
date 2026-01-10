package com.retail.inventory.order_service.domain.repository.order;

import com.retail.inventory.order_service.domain.model.order.OrderRetry;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RetryRepository extends JpaRepository<OrderRetry, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r FROM OrderRetry r
        WHERE r.retryCount < :max_retries
        ORDER BY r.createdAt ASC
    """)
    List<OrderRetry> findBatchForProcessing(@Param("max_retries") int maxRetries, Pageable pageable);
}
