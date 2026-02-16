package com.retail.inventory.inventory_service.domain.model.order;

import com.retail.inventory.inventory_service.domain.model.order.metadata.ReservationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@NoArgsConstructor
@Getter
@Entity
@Table(name = "reserved_inventory")
public class ReservedInventory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Column(name = "order_id", nullable = false)
    private Long orderId;
    @Setter
    @Column(name = "sku", nullable = false)
    private String sku;
    @Setter
    @Column(name = "quantity", nullable = false)
    private int quantity;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ReservationStatus status;
    @Setter
    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public ReservedInventory(Long orderId, String sku, int quantity) {
        this.orderId = orderId;
        this.sku = sku;
        this.quantity = quantity;

        this.reserve();
    }

    public void reserve() {
        status = ReservationStatus.RESERVED;
    }

    public void release() {
        status = ReservationStatus.RELEASED;
    }

    public void fail() {
        status = ReservationStatus.FAILED;
    }

    public void commit() {
        status = ReservationStatus.COMMITTED;
    }
}
