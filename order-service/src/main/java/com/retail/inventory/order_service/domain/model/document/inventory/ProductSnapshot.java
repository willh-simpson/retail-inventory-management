package com.retail.inventory.order_service.domain.model.document.inventory;

import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Map;

@Getter
@Document("product_snapshot")
public class ProductSnapshot {
    @Id
    private String id;

    @Setter
    @Field("sku")
    private String sku;
    @Setter
    @Field("name")
    private String name;
    @Setter
    @Field("description")
    private String description;
    @Setter
    @Field("price")
    private double price;
    @Setter
    @Field("attributes")
    private Map<String, Object> attributes;

    @Field("version")
    private final Long version;

    public ProductSnapshot(String sku, String name, String description, double price, Map<String, Object> attributes, Long version) {
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.price = price;
        this.attributes = attributes;
        this.version = version;
    }
}
