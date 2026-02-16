package com.retail.inventory.order_service.domain.model.order;

import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@NoArgsConstructor
@Getter
@Entity
@Table(name = "order_status_history")
public class OrderStatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;
    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", nullable = false)
    private OrderStatus previousStatus;
    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false)
    private OrderStatus newStatus;
    @CreationTimestamp
    @Column(name = "timestamp", nullable = false)
    private Instant timestamp;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> metadata;

    public static final Map<String, Object> EMPTY_METADATA = Collections.emptyMap();

    public OrderStatusHistory(Long orderId, OrderStatus previous, OrderStatus next, Map<String, Object> metadata) {
        this.orderId = orderId;
        this.previousStatus = previous;
        this.newStatus = next;
        this.metadata = new HashMap<>(metadata);
    }
}
