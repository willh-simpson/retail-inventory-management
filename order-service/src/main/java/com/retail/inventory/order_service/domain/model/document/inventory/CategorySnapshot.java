package com.retail.inventory.order_service.domain.model.document.inventory;

import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Getter
@Document("category_snapshot")
public class CategorySnapshot {
    @Id
    private String id;

    @Setter
    @Field("name")
    private String name;
    @Setter
    @Field("description")
    private String description;

    @Field("version")
    private final Long version;

    public CategorySnapshot(String name, String description, Long version) {
        this.name = name;
        this.description = description;
        this.version = version;
    }
}
