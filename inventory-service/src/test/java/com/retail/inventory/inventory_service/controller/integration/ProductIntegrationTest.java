package com.retail.inventory.inventory_service.controller.integration;

import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;
import com.retail.inventory.inventory_service.domain.repository.inventory.CategoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.ProductRepository;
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
public class ProductIntegrationTest {
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProductRepository proRepo;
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

    private static final String URI = "/api/products";

    @BeforeEach
    void resetSequences() {
        jdbc.execute("TRUNCATE TABLE products RESTART IDENTITY CASCADE");
        jdbc.execute("TRUNCATE TABLE categories RESTART IDENTITY CASCADE");
    }

    @Test
    @WithMockUser
    void addProductAndUpdatePrice_success() throws Exception {
        // create
        Category cat = catRepo.save(
                new Category(
                        "cat",
                        "test desc"
                )
        );

        String createRequest = """
                {
                    "sku": "00589837",
                    "name": "pro",
                    "description": "test desc",
                    "price": 9.99,
                    "category_id": %d
                }
                """.formatted(cat.getId());

        mvc.perform(post(URI)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequest)
                )
                .andExpect(status().isCreated());

        Product saved = proRepo.findBySku("00589837")
                .orElseThrow();
        assertThat(saved.getCategory().getId()).isEqualTo(cat.getId());

        // update
        String updateRequest = """
                {
                    "price": 8.99
                }
                """;

        mvc.perform(put(URI + "/{id}/price", saved.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest)
                )
                .andExpect(status().isOk());

        Product updated = proRepo.findById(saved.getId())
                .orElseThrow();
        assertThat(updated.getPrice()).isEqualTo(8.99);
    }
}
