package com.retail.inventory.catalog_service.api.controller;

import com.retail.inventory.catalog_service.api.dto.request.CategoryRequest;
import com.retail.inventory.catalog_service.api.dto.request.ConfigureCategoryRequest;
import com.retail.inventory.catalog_service.api.dto.request.MoveCategoryRequest;
import com.retail.inventory.catalog_service.api.dto.response.CategoryResponse;
import com.retail.inventory.catalog_service.application.service.CategoryService;
import com.retail.inventory.catalog_service.domain.model.catalog.Category;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/catalog/categories")
public class CategoryController {
    private final CategoryService service;

    @PostMapping
    public ResponseEntity<CategoryResponse> addCategory(@RequestBody CategoryRequest req) {
        Category category = service.addCategory(req);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(CategoryResponse.fromEntity(category));
    }

    @GetMapping("/{category_id}")
    public ResponseEntity<CategoryResponse> getCategory(@PathVariable("category_id") String categoryId) {
        Category category = service.getCategory(categoryId);

        return ResponseEntity.ok(CategoryResponse.fromEntity(category));
    }

    @GetMapping("/parent/{parent_id}")
    public ResponseEntity<List<CategoryResponse>> getCategoriesFromParent(@PathVariable("parent_id") String parentId) {
        List<Category> childCategories = service.getCategoriesFromParent(parentId);

        return ResponseEntity.ok(CategoryResponse.fromEntityList(childCategories));
    }

    @PatchMapping("/{category_id}/configure")
    public ResponseEntity<CategoryResponse> configureCategory(@PathVariable("category_id") String categoryId, @RequestBody ConfigureCategoryRequest req) {
        Category category = service.configureCategory(categoryId, req);

        return ResponseEntity.ok(CategoryResponse.fromEntity(category));
    }

    @PatchMapping("/{category_id}/move")
    public ResponseEntity<CategoryResponse> moveCategory(@PathVariable("category_id") String categoryId, @RequestBody MoveCategoryRequest req) {
        Category category = service.moveCategory(categoryId, req);

        return ResponseEntity.ok(CategoryResponse.fromEntity(category));
    }
}
