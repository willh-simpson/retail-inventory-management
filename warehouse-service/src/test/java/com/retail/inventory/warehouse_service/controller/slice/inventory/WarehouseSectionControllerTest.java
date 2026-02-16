package com.retail.inventory.warehouse_service.controller.slice.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.warehouse_service.api.controller.inventory.WarehouseSectionController;
import com.retail.inventory.warehouse_service.api.dto.request.inventory.CreateWarehouseSectionRequest;
import com.retail.inventory.warehouse_service.application.service.inventory.WarehouseSectionService;
import com.retail.inventory.warehouse_service.domain.model.inventory.WarehouseSection;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WarehouseSectionController.class)
@AutoConfigureMockMvc(addFilters = false)
public class WarehouseSectionControllerTest {
    @Autowired
    private MockMvc mvc;

    @MockBean
    private WarehouseSectionService warehouseSectionService;

    @Autowired
    private ObjectMapper mapper;

    private static final String URI = "/api/warehouse/sections";

    @Test
    void createWarehouseSection_201() throws Exception {
        CreateWarehouseSectionRequest req =
                new CreateWarehouseSectionRequest(
                        "section 1",
                        "section_1",
                        1L
                );
        WarehouseSection section = new WarehouseSection(
                "section 1",
                "section_1",
                1L
        );

        when(warehouseSectionService.createWarehouseSection(any()))
                .thenReturn(section);

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("section_1"));
    }

    @Test
    void getWarehouseSection_200() throws Exception {
        WarehouseSection section = new WarehouseSection(
                "section 1",
                "section_1",
                1L
        );

        when(warehouseSectionService.getWarehouseSection("section_1"))
                .thenReturn(section);

        mvc.perform(get(URI + "/{section_code}", "section_1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("section_1"));
    }
}
