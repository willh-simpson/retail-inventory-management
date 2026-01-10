package com.retail.inventory.inventory_service.domain.model.inventory;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * holds data for each product from "products" table in postgres db
 */
@NoArgsConstructor
@Getter
@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // serial primary key to ensure uniqueness in table entries

    // product information
    @Setter
    @Column(name = "sku", nullable = false)
    private String sku;
    @Setter
    @Column(name = "name", nullable = false)
    private String name;
    @Setter
    @Column(name = "description", nullable = false)
    private String description;
    @Setter
    @Column(name = "price", nullable = false)
    private double price;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    public Product(Long id, String sku, String name, String description, double price, Category category) {
        this.id = id;
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
    }

    public Product(String sku, String name, String description, double price, Category category) {
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
    }
}
