package com.retail.inventory.inventory_service.controller.integration;

import com.retail.inventory.inventory_service.application.service.InventoryService;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.repository.inventory.CategoryRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.consumer.fulfillment.OrderFulfilledEventConsumer;
import com.retail.inventory.inventory_service.infrastructure.messaging.consumer.fulfillment.OrderFulfillmentFailedEventConsumer;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.CategoryEventProducer;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.InventoryEventProducer;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.ProductEventProducer;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.order.InventoryReservationEventProducer;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.order.StockCommittedEventProducer;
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

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class CategoryIntegrationTest {
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private MockMvc mvc;

    @Autowired
    private CategoryRepository catRepo;

    /*
     * required mocks for spring boot to start up properly
     */
    @MockBean
    private CategoryEventProducer ceProducer;
    @MockBean
    private InventoryEventProducer ieProducer;
    @MockBean
    private ProductEventProducer peProducer;
    @MockBean
    private OrderFulfilledEventConsumer ofeConsumer;
    @MockBean
    private OrderFulfillmentFailedEventConsumer offeConsumer;
    @MockBean
    private InventoryReservationEventProducer ireProducer;
    @MockBean
    private StockCommittedEventProducer sceProducer;

    @MockBean
    private InventoryService inventoryService;

    private static final String URI = "/api/categories";

    @BeforeEach
    void resetSequences() {
        jdbc.execute("TRUNCATE TABLE categories RESTART IDENTITY CASCADE");
    }

    @Test
    @WithMockUser
    void addAndUpdateCategory_success() throws Exception {
        // create
        String createRequest = """
                {
                    "name": "cat",
                    "description": "test desc"
                }
                """;

        mvc.perform(post(URI)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequest)
                )
                .andExpect(status().isCreated());

        Category saved = catRepo.findByName("cat")
                .orElseThrow();
        assertThat(saved.getDescription()).isEqualTo("test desc");

        // update
        String updateRequest = """
                {
                    "name": "new cat"
                }
                """;

        mvc.perform(put(URI + "/{id}/name", saved.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest)
                )
                .andExpect(status().isOk());

        Category updated = catRepo.findById(saved.getId())
                .orElseThrow();
        assertThat(updated.getName()).isEqualTo("new cat");
    }
}
