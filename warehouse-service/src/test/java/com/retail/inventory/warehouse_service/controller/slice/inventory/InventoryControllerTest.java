package com.retail.inventory.warehouse_service.controller.slice.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.warehouse_service.api.controller.inventory.InventoryController;
import com.retail.inventory.warehouse_service.api.dto.request.inventory.CreateInventoryItemRequest;
import com.retail.inventory.warehouse_service.application.service.inventory.InventoryService;
import com.retail.inventory.warehouse_service.domain.model.inventory.InventoryItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InventoryController.class)
@AutoConfigureMockMvc(addFilters = false)
public class InventoryControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private InventoryService inventoryService;

    private static final String URI = "/api/warehouse/inventory";

    @Test
    void createInventoryItem_201() throws Exception {
        CreateInventoryItemRequest request =
                new CreateInventoryItemRequest(
                        "00010001",
                        "test",
                        1L,
                        5
                );

        InventoryItem item = new InventoryItem(
                "00010001",
                "test",
                1L,
                5
        );

        when(inventoryService.createInventoryItem(any()))
                .thenReturn(item);

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("00010001"))
                .andExpect(jsonPath("$.section_id").value(1L));
    }

    @Test
    void getInventoryBySku_200() throws Exception {
        InventoryItem item = new InventoryItem(
                "00010001",
                "test",
                1L,
                5
        );

        when(inventoryService.getInventoryBySku("00010001"))
                .thenReturn(item);

        mvc.perform(get(URI + "/{sku}", "00010001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("00010001"));
    }

    @Test
    void getInventoryBySectionId_200() throws Exception {
        InventoryItem item = new InventoryItem(
                "00010001",
                "test",
                1L,
                5
        );

        when(inventoryService.getInventoryBySectionId(1L))
                .thenReturn(List.of(item));

        mvc.perform(get(URI + "/section/{section_id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("00010001"));
    }
}
