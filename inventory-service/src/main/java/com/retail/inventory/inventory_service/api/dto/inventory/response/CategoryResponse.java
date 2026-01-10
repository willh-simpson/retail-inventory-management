package com.retail.inventory.inventory_service.api.dto.inventory.response;

import com.retail.inventory.inventory_service.domain.model.inventory.Category;

import java.util.ArrayList;
import java.util.List;

public record CategoryResponse(Long id, String name, String description) {
    public static CategoryResponse fromEntity(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getDescription());
    }

    public static List<CategoryResponse> fromEntityList(List<Category> categories) {
        List<CategoryResponse> dtoList = new ArrayList<>();

        for (Category category : categories) {
            dtoList.add(fromEntity(category));
        }

        return dtoList;
    }
}
