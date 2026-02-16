package com.retail.inventory.warehouse_service.controller.slice.manifest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.warehouse_service.api.controller.manifest.ManifestSectionController;
import com.retail.inventory.warehouse_service.api.dto.request.manifest.CreateManifestSectionRequest;
import com.retail.inventory.warehouse_service.api.dto.request.manifest.UpdateManifestSectionRequest;
import com.retail.inventory.warehouse_service.application.service.manifest.ManifestSectionService;
import com.retail.inventory.warehouse_service.domain.model.manifest.ManifestSection;
import com.retail.inventory.warehouse_service.domain.model.metadata.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ManifestSectionController.class)
@AutoConfigureMockMvc(addFilters = false)
public class ManifestSectionControllerTest {
    @Autowired
    private MockMvc mvc;

    @MockBean
    private ManifestSectionService manifestSectionService;

    @Autowired
    private ObjectMapper mapper;

    private static final String URI = "/api/warehouse/manifests/sections";

    @Test
    void createManifestSection_201() throws Exception {
        CreateManifestSectionRequest req = new CreateManifestSectionRequest(
                "store-1",
                LocalDate.now(),
                "section_1",
                List.of(),
                "user-1",
                UserRole.EMPLOYEE
        );

        ManifestSection section = new ManifestSection(
                "store-1",
                LocalDate.now(),
                "section_1",
                List.of(),
                "user-1",
                UserRole.EMPLOYEE
        );

        when(manifestSectionService.createManifestSection(any()))
                .thenReturn(section);

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.store_id").value("store-1"))
                .andExpect(jsonPath("$.created_by_user_id").value("user-1"))
                .andExpect(jsonPath("$.created_by_user_role").value("EMPLOYEE"));
    }

    @Test
    void updateManifestSection_200() throws Exception {
        UpdateManifestSectionRequest request = new UpdateManifestSectionRequest(List.of());

        ManifestSection section = new ManifestSection(
                "store-1",
                LocalDate.now(),
                "section_1",
                List.of(),
                "user-1",
                UserRole.EMPLOYEE
        );

        when(manifestSectionService.updateManifestSection(anyString(), any()))
                .thenReturn(section);

        mvc.perform(put(URI + "/{id}/update", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void completeManifestSection_200() throws Exception {
        ManifestSection section = new ManifestSection(
                "store-1",
                LocalDate.now(),
                "section_1",
                List.of(),
                "user-1",
                UserRole.EMPLOYEE
        );

        when(manifestSectionService.completeManifestSection(anyString()))
                .thenReturn(section);

        mvc.perform(put(URI + "/{id}/complete", 1L))
                .andExpect(status().isOk());
    }

    @Test
    void approveManifestSection_200() throws Exception {
        ManifestSection section = new ManifestSection(
                "store-1",
                LocalDate.now(),
                "section_1",
                List.of(),
                "user-1",
                UserRole.EMPLOYEE
        );

        when(manifestSectionService.approveManifestSection("manifest-1", "manager-1"))
                .thenReturn(section);

        mvc.perform(put(URI + "/{manifest_section_id}/approve", 1L)
                        .param("managerId", "manager-1"))
                .andExpect(status().isOk());
    }
}
