package com.retail.inventory.warehouse_service.domain.model.inventory;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@NoArgsConstructor
@Getter
@Entity
@Table(
        name = "inventory",
        indexes = {
                @Index(name = "idx_sku", columnList = "sku"),
                @Index(name = "idx_section", columnList = "section_id")
        }
)
public class InventoryItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Column(name = "sku", nullable = false, unique = true)
    private String sku;
    @Setter
    @Column(name = "name", nullable = false, length = 20)
    private String name;
    @Setter
    @Column(name = "section_id", nullable = false)
    private Long sectionId;
    @Setter
    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Setter
    @Column(name = "last_updated", nullable = false)
    private Instant lastUpdated;

    @ManyToOne(optional = false)
    @JoinColumn(
            name = "section_id",
            insertable = false,
            updatable = false
    )
    private WarehouseSection section;

    public InventoryItem(
            String sku,
            String name,
            Long sectionId,
            int quantity
    ) {
        this.sku = sku;
        this.name = name;
        this.sectionId = sectionId;
        this.quantity = quantity;

        update();
    }

    public void update() {
        lastUpdated = Instant.now();
    }
}
