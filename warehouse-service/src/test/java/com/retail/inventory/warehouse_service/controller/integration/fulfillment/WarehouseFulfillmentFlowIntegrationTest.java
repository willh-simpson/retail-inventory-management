package com.retail.inventory.warehouse_service.controller.integration.fulfillment;

import com.retail.inventory.warehouse_service.domain.repository.fulfillment.WarehouseFulfillmentSnapshotRepository;
import com.retail.inventory.warehouse_service.domain.repository.inventory.InventoryRepository;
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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Testcontainers
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class WarehouseFulfillmentFlowIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private ManifestSectionRepository sectionRepo;
    @Autowired
    private OrderManifestRepository manifestRepo;
    @Autowired
    private InventoryRepository inventoryRepo;
    @Autowired
    private WarehouseFulfillmentSnapshotRepository snapshotRepo;

    @MockBean
    private WarehouseFulfillmentCompletedEventProducer fulfillmentProducer;
    @MockBean
    private OrderManifestSubmittedEventProducer manifestProducer;

    private static final String SECTION_URI = "/api/warehouse/manifests/sections";
    private static final String MANIFEST_URI = "/api/warehouse/manifests";

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void mongoProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongo::getReplicaSetUrl);
    }

    @BeforeEach
    void reset() {
        snapshotRepo.deleteAll();
        manifestRepo.deleteAll();
        sectionRepo.deleteAll();
        inventoryRepo.deleteAll();
    }

    @Test
    @WithMockUser
    void warehouseFullOrderLifecycle_success() throws Exception {
        LocalDate today = LocalDate.now();

        mvc.perform(
                post(SECTION_URI)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "store_id": "store-1",
                            "order_date": "%s",
                            "section_code": "section_1",
                            "items": [
                                {
                                    "sku": "00010001",
                                    "quantity": 5
                                }
                            ],
                            "created_by_user_id": "user-1",
                            "created_by_user_role": "EMPLOYEE"
                        }
                        """.formatted(today))
        ).andExpect(status().isCreated());

        String sectionId = sectionRepo.findAll().get(0).getId();

        mvc.perform(
                put(SECTION_URI + "/{section_id}/complete", sectionId)
                        .with(csrf())
        )
                .andExpect(status().isOk());

        mvc.perform(
                put(SECTION_URI + "/{section_id}/approve", sectionId)
                        .with(csrf())
                        .param("managerId", "manager-1")
        )
                .andExpect(status().isOk());

        mvc.perform(
                post(MANIFEST_URI + "/submit")
                        .with(csrf())
                        .param("storeId", "store-1")
                        .param("orderDate", today.toString())
        )
                .andExpect(status().isCreated());

        assertThat(manifestRepo.findAll()).hasSize(1);
    }
}
