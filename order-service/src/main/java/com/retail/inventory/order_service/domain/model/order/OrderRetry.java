package com.retail.inventory.order_service.domain.model.order;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@NoArgsConstructor
@Getter
@Entity
@Table(name = "order_retries")
public class OrderRetry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @ManyToOne
    @JoinColumn(name = "order_id")
    private Order order;

    @Setter
    @Column(name = "retry_count", nullable = false)
    private int retryCount;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "last_attempted_at", nullable = false)
    private Instant lastAttemptedAt;

    public OrderRetry(Order order, Instant createdAt) {
        this.order = order;
        this.createdAt = createdAt;
        this.lastAttemptedAt = createdAt; // prevent field from being null
        this.retryCount = 0;
    }

    @Override
    public String toString() {
        return "OrderRetry: { " +
                "id: " + id +
                ", orderId: " + order.getId() +
                ", retryCount: " + retryCount +
                ", createdAt: " + createdAt +
                ", lastAttemptedAt: " + lastAttemptedAt +
                " }";
    }

    public void incrementCount() {
        retryCount++;
        lastAttemptedAt = Instant.now();
    }
}
