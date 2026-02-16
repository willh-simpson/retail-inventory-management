package com.retail.inventory.order_service.domain.model.order;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@Getter
@Entity
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Column(name = "customer_id", nullable = false)
    private String customerId;
    @Setter
    @Column(name = "total", nullable = false)
    private double total;
    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OrderStatus status;
    @Setter
    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Setter
    @Column
    private boolean isCreatedAndPublished;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<OrderItem> items = new ArrayList<>();

    public Order(OrderStatus status, List<OrderItem> items) {
        this.status = status;
        this.isCreatedAndPublished = false;

        this.customerId = "TEMPORARY"; // TODO: remove this once feature is implemented

        addItems(items);
    }

    @Override
    public String toString() {
        return "Order: { " +
                "id: " + id +
                ", customerId: " + customerId +
                ", total: " + total +
                ", status: " + status +
                ", createdAt: " + createdAt +
                ", items.size(): " + items.size() +
                " }";
    }

    public void addItems(List<OrderItem> items) {
        items.forEach(this::addItem);
    }

    public void addItem(OrderItem item) {
        item.setOrder(this);
        this.items.add(item);
    }

    public void setItems(List<OrderItem> items) {
        this.items = new ArrayList<>(items); // Order.items must be mutable
    }
}
