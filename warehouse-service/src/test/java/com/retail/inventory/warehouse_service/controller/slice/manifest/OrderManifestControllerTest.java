package com.retail.inventory.warehouse_service.controller.slice.manifest;

import com.retail.inventory.warehouse_service.api.controller.manifest.OrderManifestController;
import com.retail.inventory.warehouse_service.application.service.manifest.OrderManifestService;
import com.retail.inventory.warehouse_service.domain.model.manifest.OrderManifest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderManifestController.class)
@AutoConfigureMockMvc(addFilters = false)
public class OrderManifestControllerTest {
    @Autowired
    private MockMvc mvc;

    @MockBean
    private OrderManifestService manifestService;

    private static final String URI = "/api/warehouse/manifests";

    @Test
    void submitOrder_201() throws Exception {
        LocalDate today = LocalDate.now();
        OrderManifest manifest = new OrderManifest(
                "store-1",
                today,
                List.of()
        );

        when(manifestService.submitOrder("store-1", today))
                .thenReturn(manifest);

        mvc.perform(post(URI + "/submit")
                        .param("storeId", "store-1")
                        .param("orderDate", today.toString()))
                .andExpect(status().isCreated());
    }

    @Test
    void getOrderManifest_200() throws Exception {
        OrderManifest manifest = new OrderManifest(
                "store-1",
                LocalDate.now(),
                List.of()
        );

        when(manifestService.getOrderManifest("manifest-1"))
                .thenReturn(manifest);

        mvc.perform(get(URI + "/{manifest_id}", "manifest-1"))
                .andExpect(status().isOk());
    }
}
