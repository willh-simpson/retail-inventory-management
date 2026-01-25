package com.retail.inventory.catalog_service.domain.model.catalog;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.ArrayList;
import java.util.List;

@Getter
@Document(collection = "categories")
public class Category {
    @Id
    private String id;

    @Setter
    @Field("name")
    private String name;
    @Setter
    @Field("description")
    private String description;
    @Setter
    @Field("parent_id")
    private String parentId;
    @Field("path")
    private List<String> path;

    public static final String UNCONFIGURED_CATEGORIES_PARENT = "unconfigured_categories";

    public Category(String id, String name, String description, String parentId) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.parentId = parentId;
    }

    public static Category unconfiguredParent() {
        Category unconfigured = new Category(
                UNCONFIGURED_CATEGORIES_PARENT,
                "Unconfigured Categories",
                "Retrieved from outside services. Need to be fully configured and set to proper path.",
                null
        );
        unconfigured.reparent(null);

        return unconfigured;
    }

    public boolean isUnconfigured() {
        return parentId.equals(UNCONFIGURED_CATEGORIES_PARENT);
    }

    public void reparent(Category newParent) {
        if (newParent == null) {
            this.parentId = null;
            this.path = List.of(this.id);
        } else {
            assertNotRecursivePath(newParent);

            this.parentId = newParent.getId();
            this.path = updatePathFromParent(newParent);
        }
    }

    private List<String> updatePathFromParent(Category parent) {
        List<String> newPath = new ArrayList<>(parent.getPath());
        newPath.add(this.id);

        return newPath;
    }

    private void assertNotRecursivePath(Category parent) {
        if (parent.getPath().contains(this.id)) {
            throw new IllegalStateException(
                    "Cannot move category \"" + this.id + "\" under its own child category \"" + parent.getId() + "\""
            );
        }
    }
}
