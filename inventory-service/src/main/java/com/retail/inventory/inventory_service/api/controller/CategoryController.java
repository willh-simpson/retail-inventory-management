package com.retail.inventory.inventory_service.api.controller;

import com.retail.inventory.inventory_service.api.dto.inventory.response.CategoryResponse;
import com.retail.inventory.inventory_service.api.dto.inventory.request.CategoryNameRequest;
import com.retail.inventory.inventory_service.api.dto.inventory.request.CategoryRequest;
import com.retail.inventory.inventory_service.application.service.CategoryService;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * implement application to server connection with "categories" table in postgres db
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> addCategory(@RequestBody CategoryRequest req) {
        Category category = service.addCategory(req);

        // POST request needs to return HTTP status 201
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(CategoryResponse.fromEntity(category));
    }

    @GetMapping("/{name}")
    public ResponseEntity<CategoryResponse> getCategory(@PathVariable String name) {
        Category category = service.getCategory(name);

        // ok() returns HTTP status 200
        return ResponseEntity.ok(CategoryResponse.fromEntity(category));
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getAllCategories() {
        List<Category> categories = service.getAllCategories();

        return ResponseEntity.ok(CategoryResponse.fromEntityList(categories));
    }

    @PutMapping("/{id}/name")
    public ResponseEntity<CategoryResponse> changeName(@PathVariable Long id, @RequestBody CategoryNameRequest req) {
        Category category = service.changeName(id, req.name());

        return ResponseEntity.ok(CategoryResponse.fromEntity(category));
    }
}
