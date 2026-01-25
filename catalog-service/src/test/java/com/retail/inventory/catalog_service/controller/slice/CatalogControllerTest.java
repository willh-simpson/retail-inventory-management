package com.retail.inventory.catalog_service.controller.slice;

import com.retail.inventory.catalog_service.api.controller.CatalogController;
import com.retail.inventory.catalog_service.application.exception.ItemNotFoundException;
import com.retail.inventory.catalog_service.application.service.CatalogService;
import com.retail.inventory.catalog_service.domain.model.catalog.CatalogItem;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.StatusDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CatalogController.class)
@AutoConfigureMockMvc(addFilters = false)
public class CatalogControllerTest {
    @Autowired
    private MockMvc mvc;

    @MockBean
    private CatalogService catalogService;

    private static final String URI = "/api/catalog";

    @Test
    void getCatalogItem_200() throws Exception {
        CatalogItem item = new CatalogItem(
                "00010001",
                "item 1",
                "desc",
                "aisle 1",
                9.99,
                5,
                6,
                "category-1",
                List.of(
                        "category-parent", "category-1"
                )
        );

        when(catalogService.getCatalogItem("00010001"))
                .thenReturn(item);

        mvc.perform(get(URI + "/{product_sku}", "00010001"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.product_sku").value("00010001"))
                .andExpect(jsonPath("$.available_quantity").value(5))
                .andExpect(jsonPath("$.category_id").value("category-1"))
                .andExpect(jsonPath("$.category_path.length()").value(2))
                .andExpect(jsonPath("$.category_path[0]").value("category-parent"))
                .andExpect(jsonPath("$.category_path[1]").value("category-1"));
    }

    @Test
    void getCatalogItem_404() throws Exception {
        when(catalogService.getCatalogItem("00010001"))
                .thenThrow(
                        new ItemNotFoundException(
                                ItemNotFoundException.PRODUCT_SKU,
                                "00010001"
                        )
                );

        mvc.perform(get(URI + "/{product_sku}", "00010001"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("catalog_item_not_found"))
                .andExpect(jsonPath("$.message").value("Product SKU not found -> 00010001"));
    }

    @Test
    void searchCatalog_withFilters_200() throws Exception {
        CatalogItem item = new CatalogItem(
                "00010001",
                "item 1",
                "desc",
                "aisle 1",
                9.99,
                5,
                6,
                "category-1",
                List.of(
                        "category-parent", "category-1"
                )
        );
        item.activate(
                StatusDetails.builder()
                        .message(StatusDetails.AVAILABLE)
                        .build()
        );

        when(catalogService.searchCatalog(
                anyString(),
                anyBoolean(),
                anyBoolean(),
                anyBoolean(),
                anyInt(),
                anyInt(),
                anyString(),
                anyString()
        ))
                .thenReturn(List.of(item));

        mvc.perform(get(URI + "/search")
                        .param("categoryId", "category-1")
                        .param("includeSubcategories", "true")
                        .param("activeOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].product_sku").value("00010001"))
                .andExpect(jsonPath("$[0].category_id").value("category-1"));
    }

    @Test
    void addCatalogItem_201() throws Exception {
        CatalogItem item = new CatalogItem(
                "00010001",
                "item 1",
                "desc",
                "aisle 1",
                9.99,
                5,
                6,
                "category-1",
                List.of(
                        "category-parent", "category-1"
                )
        );

        when(catalogService.addCatalogItem(any()))
                .thenReturn(item);

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "product_sku": "00010001",
                            "name": "item 1",
                            "description": "desc",
                            "location": "aisle 1",
                            "price": 9.99,
                            "available_quantity": 5,
                            "reserved_quantity": 6,
                            "category_id": "category-1",
                            "category_path": [
                                "category-parent",
                                "category-1"
                            ]
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.product_sku").value("00010001"))
                .andExpect(jsonPath("$.category_path.length()").value(2))
                .andExpect(jsonPath("$.category_path[0]").value("category-parent"))
                .andExpect(jsonPath("$.category_path[1]").value("category-1"))
                .andDo(print());
    }
}
