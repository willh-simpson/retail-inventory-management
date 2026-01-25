package com.retail.inventory.catalog_service.application.service;

import com.retail.inventory.catalog_service.api.dto.request.CategoryRequest;
import com.retail.inventory.catalog_service.api.dto.request.ConfigureCategoryRequest;
import com.retail.inventory.catalog_service.api.dto.request.MoveCategoryRequest;
import com.retail.inventory.catalog_service.application.exception.ItemNotFoundException;
import com.retail.inventory.catalog_service.domain.model.catalog.Category;
import com.retail.inventory.catalog_service.domain.repository.CategoryRepository;
import com.retail.inventory.catalog_service.util.SlugUtils;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@AllArgsConstructor
@Service
public class CategoryService {
    private final CategoryRepository categoryRepo;

    @Transactional
    public Category addCategory(CategoryRequest req) {
        String id = SlugUtils.slugify(req.name());
        String parentId = SlugUtils.slugify(req.parentId());

        if (categoryRepo.existsById(id)) {
            throw new IllegalStateException("Category already exists with name -> " + req.name());
        }

        Category category = new Category(
                id,
                req.name(),
                req.description(),
                parentId
        );

        Category parent = categoryRepo.findById(parentId)
                .orElse(null);

        category.reparent(parent);

        return categoryRepo.save(category);
    }

    @Transactional
    public Category configureCategory(String categoryId, ConfigureCategoryRequest req) {
        Category category = categoryRepo.findById(categoryId)
                .orElseThrow(() -> new ItemNotFoundException(
                        ItemNotFoundException.CATEGORY,
                        categoryId
                ));

        Category parent = null;
        if (req.parentId() != null) {
            parent = categoryRepo.findById(req.parentId())
                    .orElseThrow(() -> new ItemNotFoundException(
                            ItemNotFoundException.CATEGORY,
                            req.parentId()
                    ));
        }

        category.setName(req.name());
        category.setDescription(req.description());
        category.setParentId(req.parentId());

        category.reparent(parent);

        updateChildPaths(category);

        return categoryRepo.save(category);
    }

    @Transactional
    public Category moveCategory(String categoryId, MoveCategoryRequest req) {
        Category category = categoryRepo.findById(categoryId)
                .orElseThrow(() -> new ItemNotFoundException(
                        ItemNotFoundException.CATEGORY,
                        categoryId
                ));

        Category newParent = categoryRepo.findById(req.newParentId())
                .orElseThrow(() -> new ItemNotFoundException(
                        ItemNotFoundException.CATEGORY,
                        req.newParentId()
                ));

        category.reparent(newParent);

        updateChildPaths(category);

        return categoryRepo.save(category);
    }

    public Category addUnconfiguredCategory(String id) {
        Category category = new Category(
                id,
                id,
                "",
                Category.UNCONFIGURED_CATEGORIES_PARENT
        );

        Category unconfiguredParent = categoryRepo.findById(Category.UNCONFIGURED_CATEGORIES_PARENT)
                .orElseGet(this::addUnconfiguredParent);

        category.reparent(unconfiguredParent);

        return categoryRepo.save(category);
    }

    public Category getCategory(String categoryId) {
        return categoryRepo
                .findById(categoryId)
                .orElseThrow(() ->
                        new ItemNotFoundException(
                                ItemNotFoundException.CATEGORY,
                                categoryId
                        )
                );
    }

    public List<Category> getCategoriesFromParent(String parentId) {
        return categoryRepo.findByParentId(parentId);
    }

    public List<String> findPath(String categoryId) {
        List<String> path = new ArrayList<>();

        categoryRepo.findById(categoryId)
                .ifPresentOrElse(
                        category -> path.addAll(category.getPath()),
                        () -> {
                            Category category = addUnconfiguredCategory(categoryId);
                            path.addAll(category.getPath());
                        }
                );

        return path;
    }

    private Category addUnconfiguredParent() {
        return categoryRepo.save(Category.unconfiguredParent());
    }

    private void updateChildPaths(Category parent) {
        List<Category> children = categoryRepo.findByParentId(parent.getId());

        for (Category child : children) {
            child.reparent(parent);
            categoryRepo.save(child);

            updateChildPaths(child); // cascading updates need to applied to all categories along a path in order to sync changes
        }
    }
}
