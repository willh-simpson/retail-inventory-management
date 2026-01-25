package com.retail.inventory.catalog_service.controller.integration;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.catalog_service.api.dto.response.CatalogItemResponse;
import com.retail.inventory.catalog_service.domain.model.catalog.CatalogItem;
import com.retail.inventory.catalog_service.domain.model.catalog.Category;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.ActiveStatus;
import com.retail.inventory.catalog_service.domain.model.catalog.metadata.StatusDetails;
import com.retail.inventory.catalog_service.domain.repository.CatalogRepository;
import com.retail.inventory.catalog_service.domain.repository.CategoryRepository;
import com.retail.inventory.catalog_service.infrastructure.messaging.consumer.inventory.InventoryAvailabilityUpdatedEventConsumer;
import com.retail.inventory.catalog_service.infrastructure.messaging.consumer.inventory.InventoryEventConsumer;
import com.retail.inventory.catalog_service.infrastructure.messaging.consumer.inventory.ProductEventConsumer;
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
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Testcontainers
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class CatalogIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private CatalogRepository catalogRepo;
    @Autowired
    private CategoryRepository categoryRepo;

    // kafka is tested specifically in kafka tests
    @MockBean
    private InventoryAvailabilityUpdatedEventConsumer inventoryAvailabilityUpdatedEventConsumer;
    @MockBean
    private InventoryEventConsumer inventoryEventConsumer;
    @MockBean
    private ProductEventConsumer productEventConsumer;

    private static final String URI = "/api/catalog";

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void mongoProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongo::getReplicaSetUrl);
    }

    @BeforeEach
    void resetSequences() {
        catalogRepo.deleteAll();
        categoryRepo.deleteAll();

        Category parent = new Category(
                "category-parent",
                "parent",
                "test",
                null
        );
        parent.reparent(null);
        categoryRepo.save(parent);

        Category category = new Category(
                "category-1",
                "category 1",
                "test",
                "category-parent"
        );
        category.reparent(parent);
        categoryRepo.save(category);
    }

    @Test
    @WithMockUser
    void catalogItemLifeCycle_success() throws Exception {
        mvc.perform(
                post(URI)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "product_sku": "00010001",
                            "name": "product 1",
                            "description": "test",
                            "location": "aisle 1",
                            "price": 9.99,
                            "available_quantity": 5,
                            "reserved_quantity": 6,
                            "category_id": "category-1"
                        }
                        """)
        )
                .andExpect(status().isCreated());

        CatalogItem saved = catalogRepo.findByProductSku("00010001")
                .orElseThrow();
        assertThat(saved.getPrice()).isEqualTo(9.99);
        assertThat(saved.getAvailableQuantity()).isEqualTo(5);
        assertThat(saved.getReservedQuantity()).isEqualTo(6);
        assertThat(saved.getCategoryId()).isEqualTo("category-1");
        assertThat(saved.getCategoryPath()).containsExactly(
                "category-parent", "category-1"
        );

        saved.activate(
                StatusDetails.builder()
                        .message(StatusDetails.AVAILABLE)
                        .build()
        );
        catalogRepo.save(saved);
        assertThat(saved.getStatus().getStatus()).isEqualTo(ActiveStatus.ACTIVE);

        MvcResult result = mvc.perform(
                get(URI + "/search")
                        .param("categoryId", "category-1")
                        .param("activeOnly", "true")
                        .param("availableOnly", "true")
                        .param("sortDirection", "asc")
        )
                .andExpect(status().isOk())
                .andReturn();
        String jsonResponse = result.getResponse().getContentAsString();

        List<CatalogItemResponse> items = mapper.readValue(
                jsonResponse,
                new TypeReference<>() {}
        );
        assertThat(items).hasSize(1);

        CatalogItemResponse item = items.get(0);
        assertThat(item.productSku()).isEqualTo("00010001");
        assertThat(item.status().getStatus()).isEqualTo(ActiveStatus.ACTIVE);
        assertThat(item.categoryId()).isEqualTo("category-1");
    }
}
