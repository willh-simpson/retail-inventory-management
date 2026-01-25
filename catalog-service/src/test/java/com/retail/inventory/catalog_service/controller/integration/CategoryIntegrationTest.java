package com.retail.inventory.catalog_service.controller.integration;

import com.retail.inventory.catalog_service.domain.model.catalog.Category;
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
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Testcontainers
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class CategoryIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private CategoryRepository categoryRepo;

    // kafka is tested specifically in kafka tests
    @MockBean
    private InventoryAvailabilityUpdatedEventConsumer inventoryAvailabilityUpdatedEventConsumer;
    @MockBean
    private InventoryEventConsumer inventoryEventConsumer;
    @MockBean
    private ProductEventConsumer productEventConsumer;

    private static final String URI = "/api/catalog/categories";

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void mongoProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongo::getReplicaSetUrl);
    }

    @BeforeEach
    void resetSequences() {
        categoryRepo.deleteAll();

        Category parent = Category.unconfiguredParent();
        categoryRepo.save(parent);

        Category unconfigured = new Category(
                "category-1",
                "category 1",
                "test",
                Category.UNCONFIGURED_CATEGORIES_PARENT
        );
        unconfigured.reparent(parent);

        categoryRepo.save(unconfigured);
    }

    @Test
    @WithMockUser
    void unconfiguredCategoryLifecycle_success() throws Exception {
        Category unconfigured = categoryRepo.findById("category-1")
                .orElseThrow();
        assertThat(unconfigured.getParentId())
                .isEqualTo(Category.UNCONFIGURED_CATEGORIES_PARENT);
        assertThat(unconfigured.getPath())
                .containsExactly(
                        Category.UNCONFIGURED_CATEGORIES_PARENT,
                        "category-1"
                );

        mvc.perform(
                patch(URI + "/{category_id}/configure", "category-1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "name": "category 1",
                            "description": "test",
                            "parent_id": null
                        }
                        """)
        )
                .andExpect(status().isOk());

        Category configured = categoryRepo.findById("category-1")
                .orElseThrow();
        assertThat(configured.getParentId()).isNull();
        assertThat(configured.getPath()).containsExactly(
                "category-1"
        );

        Category parent = new Category(
                "category-parent",
                "parent",
                "test",
                null
        );
        parent.reparent(null);
        categoryRepo.save(parent);

        mvc.perform(
                patch(URI + "/{category_id}/move", "category-1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "new_parent_id": "category-parent"
                            }
                        """)
        )
                .andExpect(status().isOk());

        Category moved = categoryRepo.findById("category-1")
                .orElseThrow();
        assertThat(moved.getParentId()).isEqualTo("category-parent");
        assertThat(moved.getPath()).containsExactly(
                "category-parent", "category-1"
        );
    }
}
