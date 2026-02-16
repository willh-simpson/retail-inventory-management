package com.retail.inventory.warehouse_service.controller.slice.fulfillment;

import com.retail.inventory.warehouse_service.api.controller.fulfillment.WarehouseFulfillmentController;
import com.retail.inventory.warehouse_service.api.dto.request.fulfillment.GetWarehouseFulfillmentSnapshotRequest;
import com.retail.inventory.warehouse_service.application.service.fulfillment.WarehouseFulfillmentService;
import com.retail.inventory.warehouse_service.domain.model.fulfillment.WarehouseFulfillmentSnapshot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WarehouseFulfillmentController.class)
@AutoConfigureMockMvc(addFilters = false)
public class WarehouseFulfillmentControllerTest {
    @Autowired
    private MockMvc mvc;

    @MockBean
    private WarehouseFulfillmentService warehouseFulfillmentService;

    private static final String URI = "/api/warehouse/fulfillment";

    @Test
    void getFulfillmentSnapshot_200() throws Exception {
        WarehouseFulfillmentSnapshot snapshot =
                new WarehouseFulfillmentSnapshot(
                        "store-1",
                        LocalDate.now(),
                        List.of()
                );
        GetWarehouseFulfillmentSnapshotRequest req = new GetWarehouseFulfillmentSnapshotRequest(
                "store-1",
                LocalDate.now()
        );

        when(warehouseFulfillmentService.getFulfillmentSnapshotByStoreIdAndOrderDate(req))
                .thenReturn(snapshot);

        mvc.perform(
                get(URI)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "store_id": "store-1",
                            "order_date": "%s"
                        }
                        """.formatted(LocalDate.now()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.store_id").value("store-1"))
                .andExpect(jsonPath("$.order_date").value(LocalDate.now().toString()));
    }

    @Test
    void markDelivered_200() throws Exception {
        WarehouseFulfillmentSnapshot snapshot =
                new WarehouseFulfillmentSnapshot(
                        "store-1",
                        LocalDate.now(),
                        List.of()
                );
        snapshot.setStatus(WarehouseFulfillmentSnapshot.Status.DELIVERED);

        when(warehouseFulfillmentService.markDelivered(any()))
                .thenReturn(snapshot);

        mvc.perform(
                put(URI + "/{snapshot_id}/deliver", 1L)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));
    }
}
