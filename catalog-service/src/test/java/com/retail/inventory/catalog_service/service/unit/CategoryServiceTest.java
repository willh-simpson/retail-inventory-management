package com.retail.inventory.catalog_service.service.unit;

import com.retail.inventory.catalog_service.api.dto.request.CategoryRequest;
import com.retail.inventory.catalog_service.api.dto.request.ConfigureCategoryRequest;
import com.retail.inventory.catalog_service.api.dto.request.MoveCategoryRequest;
import com.retail.inventory.catalog_service.application.service.CategoryService;
import com.retail.inventory.catalog_service.domain.model.catalog.Category;
import com.retail.inventory.catalog_service.domain.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {
    @Mock
    private CategoryRepository categoryRepo;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void addCategory_success() {
        CategoryRequest req = new CategoryRequest(
                "category 1",
                "test category",
                "category parent"
        );
        Category parent = new Category(
                "category-parent",
                "category parent",
                "test parent",
                null
        );
        parent.reparent(null);

        when(categoryRepo.existsById("category-1"))
                .thenReturn(false);
        when(categoryRepo.findById("category-parent"))
                .thenReturn(Optional.of(parent));
        when(categoryRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        Category saved = categoryService.addCategory(req);

        assertThat(saved.getId()).isEqualTo("category-1");
        assertThat(saved.getParentId()).isEqualTo("category-parent");
        assertThat(saved.getPath()).containsExactly(
                "category-parent", "category-1"
        );
    }

    @Test
    void configureCategory_success() {
        ConfigureCategoryRequest req = new ConfigureCategoryRequest(
                "category 1",
                "test category",
                "category-parent"
        );
        Category unconfigured = new Category(
                "category-1",
                "category-1",
                "",
                Category.UNCONFIGURED_CATEGORIES_PARENT
        );
        Category parent = new Category(
                "category-parent",
                "category parent",
                "test parent",
                null
        );
        parent.reparent(null);

        when(categoryRepo.findById(unconfigured.getId()))
                .thenReturn(Optional.of(unconfigured));
        when(categoryRepo.findById(parent.getId()))
                .thenReturn(Optional.of(parent));
        when(categoryRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        Category saved = categoryService.configureCategory(unconfigured.getId(), req);

        assertThat(saved.getName()).isEqualTo("category 1");
        assertThat(saved.getDescription()).isEqualTo("test category");
        assertThat(saved.getParentId()).isEqualTo("category-parent");
        assertThat(saved.getPath()).containsExactly(
                "category-parent", "category-1"
        );
    }

    @Test
    void moveCategory_success() {
        MoveCategoryRequest req = new MoveCategoryRequest(
                "category-parent-2"
        );
        Category existing = new Category(
                "category-1",
                "category 1",
                "test category",
                "category-parent-1"
        );
        Category newParent = new Category(
                "category-parent-2",
                "category parent 2",
                "test parent",
                null
        );
        newParent.reparent(null);

        when(categoryRepo.findById(existing.getId()))
                .thenReturn(Optional.of(existing));
        when(categoryRepo.findById(newParent.getId()))
                .thenReturn(Optional.of(newParent));
        when(categoryRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        Category moved = categoryService.moveCategory("category-1", req);

        assertThat(moved.getParentId()).isEqualTo("category-parent-2");
        assertThat(moved.getPath()).containsExactly(
                "category-parent-2", "category-1"
        );
    }

    @Test
    void moveCategory_failure_recursivePath() {
        MoveCategoryRequest req = new MoveCategoryRequest(
                "category-1"
        );
        Category parent = new Category(
                "category-parent-1",
                "category parent 1",
                "test parent",
                null
        );
        parent.reparent(null);
        Category child = new Category(
                "category-1",
                "category 1",
                "test category",
                "category-parent-1"
        );
        child.reparent(parent);

        when(categoryRepo.findById(child.getId()))
                .thenReturn(Optional.of(child));
        when(categoryRepo.findById(parent.getId()))
                .thenReturn(Optional.of(parent));

        assertThatThrownBy(() ->
                categoryService.moveCategory("category-parent-1", req)
        )
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void addUnconfiguredCategory_createsUnconfigured_success() {
        when(categoryRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        Category category = categoryService.addUnconfiguredCategory("category-1");

        assertThat(category.getParentId()).isEqualTo("unconfigured_categories");
        assertThat(category.getPath()).containsExactly(
                "unconfigured_categories", "category-1"
        );
    }
}
