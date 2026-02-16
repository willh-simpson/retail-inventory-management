package com.retail.inventory.order_service.controller.integration;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.retail.inventory.order_service.application.service.fulfillment.FulfillmentService;
import com.retail.inventory.order_service.application.service.inventory.ProductService;
import com.retail.inventory.order_service.application.service.order.RetryService;
import com.retail.inventory.order_service.domain.model.document.inventory.ProductSnapshot;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import com.retail.inventory.order_service.domain.repository.order.OrderRepository;
import com.retail.inventory.order_service.domain.repository.order.RetryRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.fulfillment.FulfillmentSnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.CategorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.InventorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.ProductSnapshotRepository;
import com.retail.inventory.order_service.infrastructure.model.order.OrderCreatedEvent;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.cloud.contract.wiremock.AutoConfigureWireMock;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(
        properties = {
                "inventory.service.url=http://localhost:${wiremock.server.port}/api/inventory"
        }
)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@AutoConfigureWireMock(port = 0)
public class OrderIntegrationTest {
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private MockMvc mvc;

    @Autowired
    private OrderRepository orderRepo;

    // if all mongo repositories aren't mocked then other tests will try to spin up real mongo and then crash
    @MockBean
    private CategorySnapshotRepository categorySnapshotRepo;
    @MockBean
    private InventorySnapshotRepository inventorySnapshotRepo;
    @MockBean
    private ProductSnapshotRepository productSnapshotRepo;
    @MockBean
    private FulfillmentSnapshotRepository fulfillmentSnapshotRepo;

    /*
     * required mocks so spring boot can start up
     */
    @MockBean
    private OrderCreatedEventProducer eventProducer;
    @MockBean
    private ProductService proService;
    @MockBean
    private FulfillmentService fulfillService;
    @MockBean
    private RetryService retryService;
    @MockBean
    private RetryRepository retryRepo;

    private static final String URI = "/api/orders";

    @BeforeEach
    void resetDb() {
        jdbc.execute("TRUNCATE TABLE order_items RESTART IDENTITY CASCADE");
        jdbc.execute("TRUNCATE TABLE orders RESTART IDENTITY CASCADE");
        jdbc.execute("TRUNCATE TABLE order_retries RESTART IDENTITY CASCADE");
    }

    @Test
    @Transactional
    @WithMockUser
    void orderLifecycle_success() throws Exception {
        when(proService.getProductBySku("00589837"))
                .thenReturn(
                        new ProductSnapshot(
                                "00589837",
                                "pro 1",
                                "test desc",
                                9.99,
                                Map.of(
                                        "category", "cat"
                                ),
                                1L
                        )
                );
        when(proService.getProductBySku("00010001"))
                .thenReturn(
                        new ProductSnapshot(
                                "00010001",
                                "pro 2",
                                "test desc",
                                19.99,
                                Map.of(
                                        "category", "cat"
                                ),
                                1L
                        )
                );

        stubFor(WireMock.put(urlEqualTo("/api/inventory/reserve"))
                .willReturn(okJson("""
                        {
                            "successful": true,
                            "status": "SUCCESS",
                            "message": "Order reserved successfully"
                        }
                        """)));

        String req = """
                {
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
                """;

        mvc.perform(MockMvcRequestBuilders.post(URI)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(req)
                )
                .andExpect(status().isCreated());

        Order order = orderRepo.findAll().get(0);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getTotal()).isEqualByComparingTo(9.99 * 5 + 19.99 * 4);
        assertThat(order.getItems()).hasSize(2);

        verify(eventProducer).publish(any(OrderCreatedEvent.class));
    }
}
