package com.retail.inventory.inventory_service.domain.model.inventory;

import com.retail.inventory.inventory_service.domain.model.order.ReservedInventory;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * holds data for amount of each product on hand held in "products" table and amount to be dispatched
 * from "inventory" table in postgres db
 */
@NoArgsConstructor
@Getter
@Entity
@Table(name = "inventory")
public class InventoryItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // ensure uniqueness for each entry, not to be confused with Product.id

    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product; // shares id with Product.id

    @Setter
    @Column(name = "quantity", nullable = false)
    private int quantity;
    @Setter
    @Column(name = "location", nullable = false)
    private String location;
    @Setter
    @Column(name = "last_updated", nullable = false)
    private Instant lastUpdated;

    public static final Long DNE_ID = -1L;

    public InventoryItem(Long id, Product product, int quantity, String location, Instant lastUpdated) {
        this.id = id;
        this.product = product;
        this.quantity = quantity;
        this.location = location;
        this.lastUpdated = lastUpdated;
    }

    public InventoryItem(Product product, int quantity, String location, Instant lastUpdated) {
        this.product = product;
        this.quantity = quantity;
        this.location = location;
        this.lastUpdated = lastUpdated;
    }

    public InventoryItem(Product product, int quantity, String location) {
        this.product = product;
        this.quantity = quantity;
        this.location = location;
        this.lastUpdated = Instant.now();
    }

    public static InventoryItem doesNotExist(String sku, int quantity) {
        return new InventoryItem(
                DNE_ID,
                new Product(
                        null,
                        sku,
                        null,
                        null,
                        0,
                        null
                ),
                quantity,
                null,
                null
        );
    }
}
