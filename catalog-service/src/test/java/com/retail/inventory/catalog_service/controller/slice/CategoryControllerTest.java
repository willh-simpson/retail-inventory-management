package com.retail.inventory.catalog_service.controller.slice;

import com.retail.inventory.catalog_service.api.controller.CategoryController;
import com.retail.inventory.catalog_service.application.exception.ItemNotFoundException;
import com.retail.inventory.catalog_service.application.service.CategoryService;
import com.retail.inventory.catalog_service.domain.model.catalog.Category;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CategoryController.class)
@AutoConfigureMockMvc(addFilters = false)
public class CategoryControllerTest {
    @Autowired
    private MockMvc mvc;

    @MockBean
    private CategoryService categoryService;

    private static final String URI = "/api/catalog/categories";

    @Test
    void getCategory_200() throws Exception {
        Category parent = new Category(
                "category-parent",
                "parent",
                "test parent",
                null
        );
        parent.reparent(null);

        Category category = new Category(
                "category-1",
                "category 1",
                "test category",
                "category-parent"
        );
        category.reparent(parent);

        when(categoryService.getCategory("category-1"))
                .thenReturn(category);

        mvc.perform(get(URI + "/{category_id}", "category-1"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.name").value("category 1"))
                .andExpect(jsonPath("$.description").value("test category"))
                .andExpect(jsonPath("$.path.length()").value(2))
                .andExpect(jsonPath("$.path[0]").value("category-parent"))
                .andExpect(jsonPath("$.path[1]").value("category-1"));
    }

    @Test
    void getCategory_404() throws Exception {
        when(categoryService.getCategory("category-1"))
                .thenThrow(
                        new ItemNotFoundException(
                                ItemNotFoundException.CATEGORY,
                                "category-1"
                        )
                );

        mvc.perform(get(URI + "/{category_id}", "category-1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("category_not_found"))
                .andExpect(jsonPath("$.message").value("Category not found -> category-1"));
    }

    @Test
    void getCategoriesFromParent_200() throws Exception {
        Category parent = new Category(
                "category-parent",
                "parent",
                "test parent",
                null
        );
        parent.reparent(null);

        Category category1 = new Category(
                "category-1",
                "category 1",
                "test category",
                "category-parent"
        );
        category1.reparent(parent);

        Category category2 = new Category(
                "category-2",
                "category 2",
                "test category 2",
                "category-parent"
        );
        category2.reparent(parent);

        when(categoryService.getCategoriesFromParent("category-parent"))
                .thenReturn(
                        List.of(
                                category1, category2
                        )
                );

        mvc.perform(get(URI + "/parent/{parent_id}", "category-parent"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("category 1"))
                .andExpect(jsonPath("$[1].name").value("category 2"));
    }

    @Test
    void addCategory_201() throws Exception {
        Category parent = new Category(
                "category-parent",
                "parent",
                "test parent",
                null
        );
        parent.reparent(null);

        Category category = new Category(
                "category-1",
                "category 1",
                "test category",
                "category-parent"
        );
        category.reparent(parent);

        when(categoryService.addCategory(any()))
                .thenReturn(category);

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "name": "category 1",
                            "description": "test category",
                            "parent_id": "category-parent"
                        }
                        """)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("category 1"))
                .andExpect(jsonPath("$.path.length()").value(2))
                .andExpect(jsonPath("$.path[0]").value("category-parent"))
                .andExpect(jsonPath("$.path[1]").value("category-1"));
    }

    @Test
    void addCategory_409() throws Exception {
        when (categoryService.addCategory(any()))
                .thenThrow(
                        new IllegalStateException("Category already exists with name -> category-1")
                );

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "name": "category 1",
                            "description": "test category",
                            "parent-id": "category-parent"
                        }
                        """)
        )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("category_illegal_state"))
                .andExpect(jsonPath("$.message").value("Category already exists with name -> category-1"));
    }

    @Test
    void configureCategory_200() throws Exception {
        Category parent = new Category(
                "category-parent",
                "parent",
                "test parent",
                null
        );
        parent.reparent(null);

        Category category = new Category(
                "category-1",
                "category 1",
                "test category",
                "category-parent"
        );
        category.reparent(parent);

        when(categoryService.configureCategory(anyString(), any()))
                .thenReturn(category);

        mvc.perform(patch(URI + "/{category_id}/configure", "category-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "name": "category 1",
                            "description": "test category",
                            "parent_id": "category-parent"
                        }
                        """)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.path.length()").value(2))
                .andExpect(jsonPath("$.path[0]").value("category-parent"))
                .andExpect(jsonPath("$.path[1]").value("category-1"));
    }

    @Test
    void configureCategory_404() throws Exception {
        when(categoryService.configureCategory(anyString(), any()))
                .thenThrow(
                        new ItemNotFoundException(
                                ItemNotFoundException.CATEGORY,
                                "category-1"
                        )
                );

        mvc.perform(patch(URI + "/{category_id}/configure", "category-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "name": "category 1",
                            "description": "test category",
                            "parent_id": "category-parent"
                        }
                        """)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("category_not_found"))
                .andExpect(jsonPath("$.message").value("Category not found -> category-1"));
    }

    @Test
    void moveCategory_200() throws Exception {
        Category parent = new Category(
                "category-parent-2",
                "parent 2",
                "test parent",
                null
        );
        parent.reparent(null);

        Category category = new Category(
                "category-1",
                "category 1",
                "test category",
                "category-parent-2"
        );
        category.reparent(parent);

        when(categoryService.moveCategory(anyString(), any()))
                .thenReturn(category);

        mvc.perform(patch(URI + "/{category_id}/move", "category-parent-2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "new_parent_id": "category-parent"
                        }
                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.path.length()").value(2))
                .andExpect(jsonPath("$.path[0]").value("category-parent-2"))
                .andExpect(jsonPath("$.path[1]").value("category-1"));
    }

    @Test
    void moveCategory_404() throws Exception {
        when(categoryService.moveCategory(anyString(), any()))
                .thenThrow(
                        new ItemNotFoundException(
                                ItemNotFoundException.CATEGORY,
                                "category-1"
                        )
                );

        mvc.perform(patch(URI + "/{category_id}/move", "category-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "new_parent_id": "category-parent-2"
                        }
                        """)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("category_not_found"))
                .andExpect(jsonPath("$.message").value("Category not found -> category-1"));
    }

    @Test
    void moveCategory_409() throws Exception {
        when(categoryService.moveCategory(anyString(), any()))
                .thenThrow(
                        new IllegalStateException("Cannot move category \"category-parent\" under its own child category \"category-1\"")
                );

        mvc.perform(patch(URI + "/{category_id}/move", "category-parent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "new_parent_id": "category-1"
                        }
                        """)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("category_illegal_state"))
                .andExpect(jsonPath("$.message").value("Cannot move category \"category-parent\" under its own child category \"category-1\""));
    }
}
