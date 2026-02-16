package com.retail.inventory.order_service.controller.slice;

import com.retail.inventory.order_service.api.controller.OrderController;
import com.retail.inventory.order_service.application.service.order.OrderService;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
public class OrderControllerTest {
    @Autowired
    private MockMvc mvc;

    @MockBean
    private OrderService orderService;

    private static final String URI = "/api/orders";

    @Test
    void createOrder_201() throws Exception {
        Order order = new Order(
                OrderStatus.CONFIRMED,
                List.of()
        );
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

        when(orderService.createOrder(any()))
                .thenReturn(order);

        mvc.perform(post(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(req)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }
}
