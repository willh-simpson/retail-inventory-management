package com.retail.inventory.inventory_service.controller.integration;

import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;
import com.retail.inventory.inventory_service.domain.model.order.metadata.ReservationStatus;
import com.retail.inventory.inventory_service.domain.model.order.ReservedInventory;
import com.retail.inventory.inventory_service.domain.repository.inventory.CategoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.InventoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.ProductRepository;
import com.retail.inventory.inventory_service.domain.repository.order.ReservedInventoryRepository;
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

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class InventoryIntegrationTest {
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private MockMvc mvc;

    @Autowired
    private InventoryRepository invRepo;
    @Autowired
    private ProductRepository proRepo;
    @Autowired
    private CategoryRepository catRepo;
    @Autowired
    private ReservedInventoryRepository resRepo;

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

    private static final String URI = "/api/inventory";

    @BeforeEach
    void resetSequences() {
        jdbc.execute("TRUNCATE TABLE inventory RESTART IDENTITY CASCADE");
        jdbc.execute("TRUNCATE TABLE products RESTART IDENTITY CASCADE");
        jdbc.execute("TRUNCATE TABLE categories RESTART IDENTITY CASCADE");
        jdbc.execute("TRUNCATE TABLE reserved_inventory RESTART IDENTITY CASCADE");
    }

    @Test
    @WithMockUser
    void inventoryStockLifecycle_success() throws Exception {
        // create
        Category cat = catRepo.save(
                new Category(
                        "cat",
                        "test desc"
                )
        );
        Product pro1 = proRepo.save(
                new Product(
                        "00589837",
                        "pro 1",
                        "test desc",
                        9.99,
                        cat
                )
        );
        Product pro2 = proRepo.save(
                new Product(
                        "00010001",
                        "pro 2",
                        "test desc",
                        19.99,
                        cat
                )
        );

        String createPro1 = """
                {
                    "product_id": %d,
                    "quantity": 10,
                    "location": "aisle 1",
                    "last_updated": "%s"
                }
                """.formatted(pro1.getId(), Instant.now());
        String createPro2 = """
                {
                    "product_id": %d,
                    "quantity": 8,
                    "location": "aisle 1",
                    "last_updated": "%s"
                }
                """.formatted(pro2.getId(), Instant.now());

        mvc.perform(post(URI)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPro1)
                )
                .andExpect(status().isCreated());
        mvc.perform(post(URI)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPro2)
                )
                .andExpect(status().isCreated());

        InventoryItem item1 = invRepo.findByProductId(pro1.getId())
                .orElseThrow();
        assertThat(item1.getQuantity()).isEqualTo(10);
        InventoryItem item2 = invRepo.findByProductId(pro2.getId())
                .orElseThrow();
        assertThat(item2.getQuantity()).isEqualTo(8);

        // reserve
        String reserveRequest = """
                {
                    "order_id": %d,
                    "items": [
                        {
                            "sku": "00589837",
                            "quantity": 5
                        },
                        {
                            "sku": "00010001",
                            "quantity": 4
                        }
                    ]
                }
                """.formatted(99L);

        mvc.perform(put(URI + "/reserve")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reserveRequest)
                )
                .andExpect(status().isOk());

        InventoryItem reserved1 = invRepo.findByProductSku("00589837")
                .orElseThrow();
        InventoryItem reserved2 = invRepo.findByProductSku("00010001")
                .orElseThrow();
        // actual inventory items should not have changed quantities
        assertThat(reserved1.getQuantity()).isEqualTo(10);
        assertThat(reserved2.getQuantity()).isEqualTo(8);

        // reservation repo should indicate items are ready to commit
        List<ReservedInventory> reserved = resRepo.findByOrderId(99L);
        assertThat(reserved.size()).isEqualTo(2);
        assertThat(reserved.get(0).getQuantity()).isEqualTo(5);
        assertThat(reserved.get(0).getStatus()).isEqualTo(ReservationStatus.RESERVED);
        assertThat(reserved.get(1).getQuantity()).isEqualTo(4);
        assertThat(reserved.get(1).getStatus()).isEqualTo(ReservationStatus.RESERVED);

        // commit
        String commitRequest = """
                {
                    "order_id": %d,
                    "items": [
                        {
                            "sku": "00589837",
                            "quantity": 5
                        },
                        {
                            "sku": "00010001",
                            "quantity": 4
                        }
                    ]
                }
                """.formatted(99L);

        mvc.perform(put(URI + "/commit")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commitRequest)
                )
                .andExpect(status().isOk());

        InventoryItem committed1 = invRepo.findByProductSku("00589837")
                .orElseThrow();
        InventoryItem committed2 = invRepo.findByProductSku("00010001")
                .orElseThrow();
        // actual inventory items should have changed quantities now
        assertThat(committed1.getQuantity()).isEqualTo(5);
        assertThat(committed2.getQuantity()).isEqualTo(4);

        // reservation repo should show successful commitment processing for the entire order
        List<ReservedInventory> commits = resRepo.findByOrderId(99L);
        assertThat(commits.get(0).getStatus()).isEqualTo(ReservationStatus.COMMITTED);
        assertThat(commits.get(1).getStatus()).isEqualTo(ReservationStatus.COMMITTED);
    }
}
