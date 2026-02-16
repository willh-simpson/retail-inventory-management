package com.retail.inventory.warehouse_service.domain.model.inventory;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Entity
@Table(name = "section")
public class WarehouseSection {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Column(name = "name", nullable = false)
    private String name;
    @Column(name = "code", nullable = false, unique = true)
    private String code;
    @Setter
    @Column(name = "parent_section_id")
    private Long parentSectionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "parent_section_id",
            insertable = false,
            updatable = false
    )
    private WarehouseSection parent;

    public WarehouseSection(
            String name,
            String code,
            Long parentSectionId
    ) {
        this.name = name;
        this.code = code;
        this.parentSectionId = parentSectionId;
    }
}
