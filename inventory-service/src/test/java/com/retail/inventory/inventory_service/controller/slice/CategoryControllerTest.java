package com.retail.inventory.inventory_service.controller.slice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.inventory_service.api.controller.CategoryController;
import com.retail.inventory.inventory_service.api.dto.inventory.request.CategoryRequest;
import com.retail.inventory.inventory_service.application.exception.ItemNotFoundException;
import com.retail.inventory.inventory_service.application.exception.ItemProcessingException;
import com.retail.inventory.inventory_service.application.exception.ValidationException;
import com.retail.inventory.inventory_service.application.service.CategoryService;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@AutoConfigureMockMvc(addFilters = false)
public class CategoryControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private CategoryService service;

    private static final String URI = "/api/categories";

    @Test
    void addCategory_201() throws Exception {
        CategoryRequest req = new CategoryRequest(
                null,
                "cat",
                "test desc"
        );
        Category cat = new Category(
                1L,
                "cat",
                "test desc"
        );

        when(service.addCategory(req))
                .thenReturn(cat);

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req))
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("cat"))
                .andExpect(jsonPath("$.description").value("test desc"));
    }

    @Test
    void addCategory_400() throws Exception {
        CategoryRequest req = new CategoryRequest(
                null,
                null,
                null
        );

        when(service.addCategory(req))
                .thenThrow(
                        new ValidationException(
                                ValidationException.CATEGORY_NAME,
                                ValidationException.EMPTY_STRING
                        )
                );

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req))
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_error"))
                .andExpect(jsonPath("$.message").value("Category name must not be empty"));
    }

    @Test
    void addCategory_409() throws Exception {
        CategoryRequest req = new CategoryRequest(
                null,
                "already exists",
                "test desc"
        );

        when(service.addCategory(req))
                .thenThrow(
                        new ItemProcessingException(
                                ItemProcessingException.ITEM_CATEGORY,
                                ItemProcessingException.ALREADY_EXISTS,
                                req.name()
                        )
                );

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req))
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("item_processing_error"))
                .andExpect(jsonPath("$.message").value("Category already exists -> already exists"));
    }

    @Test
    void getCategory_200() throws Exception {
        Category cat = new Category(
                1L,
                "cat",
                "test desc"
        );

        when(service.getCategory("cat"))
                .thenReturn(cat);

        mvc.perform(get(URI + "/cat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("cat"));
    }

    @Test
    void getCategory_404() throws Exception {
        when(service.getCategory("DNE"))
                .thenThrow(
                        new ItemNotFoundException(
                                ItemNotFoundException.ITEM_CATEGORY,
                                ItemNotFoundException.TYPE_NAME,
                                "DNE"
                        )
                );

        mvc.perform(get(URI + "/DNE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("not_found"))
                .andExpect(jsonPath("$.message").value("category_name:DNE"));
    }

    @Test
    void getAllCategories_200() throws Exception {
        when(service.getAllCategories())
                .thenReturn(
                        List.of(
                                new Category(
                                        1L,
                                        "cat 1",
                                        "test desc"
                                ),
                                new Category(
                                        2L,
                                        "cat 2",
                                        "test desc"
                                )
                        )
                );

        mvc.perform(get(URI))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("cat 1"))
                .andExpect(jsonPath("$[1].name").value("cat 2"));
    }
}
