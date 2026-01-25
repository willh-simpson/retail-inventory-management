package com.retail.inventory.catalog_service.api.dto.response;

import com.retail.inventory.catalog_service.domain.model.catalog.Category;

import java.util.ArrayList;
import java.util.List;

public record CategoryResponse(
        String name,
        String description,
        List<String> path
) {
    public static CategoryResponse fromEntity(Category category) {
        return new CategoryResponse(
                category.getName(),
                category.getDescription(),
                category.getPath()
        );
    }

    public static List<CategoryResponse> fromEntityList(List<Category> categories) {
        List<CategoryResponse> dtoList = new ArrayList<>();

        for (Category category : categories) {
            dtoList.add(fromEntity(category));
        }

        return dtoList;
    }
}
