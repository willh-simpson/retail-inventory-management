package com.retail.inventory.warehouse_service.controller.integration.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.warehouse_service.domain.model.inventory.InventoryItem;
import com.retail.inventory.warehouse_service.domain.model.inventory.WarehouseSection;
import com.retail.inventory.warehouse_service.domain.repository.fulfillment.WarehouseFulfillmentSnapshotRepository;
import com.retail.inventory.warehouse_service.domain.repository.inventory.InventoryRepository;
import com.retail.inventory.warehouse_service.domain.repository.inventory.WarehouseSectionRepository;
import com.retail.inventory.warehouse_service.domain.repository.manifest.ManifestSectionRepository;
import com.retail.inventory.warehouse_service.domain.repository.manifest.OrderManifestRepository;
import com.retail.inventory.warehouse_service.infrastructure.messaging.producer.fulfillment.WarehouseFulfillmentCompletedEventProducer;
import com.retail.inventory.warehouse_service.infrastructure.messaging.producer.manifest.OrderManifestSubmittedEventProducer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Testcontainers
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class InventoryIntegrationTest {
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private WarehouseSectionRepository sectionRepo;
    @Autowired
    private InventoryRepository inventoryRepo;

    @MockBean
    private WarehouseFulfillmentCompletedEventProducer fulfillmentProducer;
    @MockBean
    private OrderManifestSubmittedEventProducer manifestProducer;

    // required mocks for startup
    @MockBean
    private WarehouseFulfillmentSnapshotRepository warehouseFulfillmentSnapshotRepo;
    @MockBean
    private OrderManifestRepository orderManifestRepo;
    @MockBean
    private ManifestSectionRepository manifestSectionRepo;

    private static final String SECTION_URI = "/api/warehouse/sections";
    private static final String INVENTORY_URI = "/api/warehouse/inventory";

    @BeforeEach
    void reset() {
        jdbc.execute("TRUNCATE TABLE inventory RESTART IDENTITY CASCADE");
        jdbc.execute("TRUNCATE TABLE section RESTART IDENTITY CASCADE");
    }

    @Test
    @Transactional
    @WithMockUser
    void warehouseInventoryLifecycle_success() throws Exception {

        // create parent section
        mvc.perform(
                post(SECTION_URI)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "name": "parent",
                            "code": "parent_section",
                            "parent_section_id": null
                        }
                        """)
        ).andExpect(status().isCreated());

        WarehouseSection parent = sectionRepo.findByCode("parent_section").orElseThrow();

        mvc.perform(
                post(SECTION_URI)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "name": "section 1",
                            "code": "section_1",
                            "parent_section_id": %d
                        }
                        """.formatted(parent.getId()))
        ).andExpect(status().isCreated());

        WarehouseSection createdSection = sectionRepo.findByCode("section_1").orElseThrow();

        mvc.perform(
                post(INVENTORY_URI)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "sku": "00010001",
                            "name": "test",
                            "section_id": %d,
                            "quantity": 5
                        }
                        """.formatted(createdSection.getId()))
        ).andExpect(status().isCreated());

        InventoryItem createdItem = inventoryRepo.findBySku("00010001").orElseThrow();

        assertThat(createdItem.getQuantity()).isEqualTo(5);
        assertThat(createdItem.getSectionId()).isEqualTo(createdSection.getId());
    }
}
