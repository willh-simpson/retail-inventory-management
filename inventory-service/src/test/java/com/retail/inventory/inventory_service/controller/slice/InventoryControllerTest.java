package com.retail.inventory.inventory_service.controller.slice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.InventoryReservationStatus;
import com.retail.inventory.inventory_service.api.controller.InventoryController;
import com.retail.inventory.inventory_service.api.dto.order.request.CommitRequest;
import com.retail.inventory.inventory_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.inventory_service.api.dto.order.response.CommitResponse;
import com.retail.inventory.inventory_service.api.dto.order.response.ReservationResponse;
import com.retail.inventory.inventory_service.application.exception.ItemProcessingException;
import com.retail.inventory.inventory_service.application.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InventoryController.class)
@AutoConfigureMockMvc(addFilters = false)
public class InventoryControllerTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private InventoryService service;

    private static final String URI = "/api/inventory";

    @Test
    void reserveStock_endpointsExists_200() throws Exception {
        ReservationRequest req = new ReservationRequest(
                99L,
                List.of()
        );
        ReservationResponse res = new ReservationResponse(
                99L,
                true,
                InventoryReservationStatus.SUCCESS,
                List.of(),
                Map.of()
        );

        when(service.reserveStock(req))
                .thenReturn(res);

        mvc.perform(put(URI + "/reserve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req))
                )
                .andExpect(status().isOk());
    }

    @Test
    void reserveStock_400() throws Exception {
        // build request to return map with -> not found, out of stock, insufficient stock
        ReservationRequest req = new ReservationRequest(
                99L,
                List.of(
                        new ReservationRequest.ReservationLineItem(
                                "dne",
                                6
                        ),
                        new ReservationRequest.ReservationLineItem(
                                "00589837",
                                5
                        ),
                        new ReservationRequest.ReservationLineItem(
                                "00010001",
                                4
                        )
                )
        );

        when(service.reserveStock(req))
                .thenReturn(
                        new ReservationResponse(
                                99L,
                                false,
                                InventoryReservationStatus.FAILURE,
                                Collections.emptyList(),
                                Map.of(
                                        "not_found", List.of(new ReservationResponse.ReservationLineItem("dne", 6)),
                                        "out_of_stock", List.of(new ReservationResponse.ReservationLineItem("00589837", 5)),
                                        "insufficient_stock", List.of(new ReservationResponse.ReservationLineItem("00010001", 4))
                                )
                        )
                );

        mvc.perform(put(URI + "/reserve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req))
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.order_id").value("99"))
                .andExpect(jsonPath("$.status").value("FAILURE"))
                .andExpect(jsonPath("$.bad_items.not_found[0].sku").value("dne"))
                .andExpect(jsonPath("$.bad_items.out_of_stock[0].sku").value("00589837"))
                .andExpect(jsonPath("$.bad_items.insufficient_stock[0].sku").value("00010001"));
    }

    @Test
    void commitStock_400() throws Exception {
        // build request to return map with -> not found, out of stock, insufficient stock
        CommitRequest req = new CommitRequest(
                99L,
                List.of(
                        new CommitRequest.CommitLineItem(
                                "dne",
                                6
                        ),
                        new CommitRequest.CommitLineItem(
                                "00589837",
                                5
                        ),
                        new CommitRequest.CommitLineItem(
                                "00010001",
                                4
                        )
                )
        );

        when(service.commitStock(req))
                .thenReturn(
                        new CommitResponse(
                                99L,
                                false,
                                Collections.emptyList(),
                                Map.of(
                                        "not_found", List.of(new CommitResponse.CommitLineItem("dne", 6)),
                                        "out_of_stock", List.of(new CommitResponse.CommitLineItem("00589837", 5)),
                                        "insufficient_stock", List.of(new CommitResponse.CommitLineItem("00010001", 4))
                                )
                        )
                );

        mvc.perform(put(URI + "/commit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req))
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.order_id").value("99"))
                .andExpect(jsonPath("$.successful").value(false))
                .andExpect(jsonPath("$.bad_items.not_found[0].sku").value("dne"))
                .andExpect(jsonPath("$.bad_items.out_of_stock[0].sku").value("00589837"))
                .andExpect(jsonPath("$.bad_items.insufficient_stock[0].sku").value("00010001"));
    }

    @Test
    void commitStock_409() throws Exception {
        CommitRequest committed = new CommitRequest(
                99L,
                List.of()
        );
        CommitRequest released = new CommitRequest(
                98L,
                List.of()
        );

        when(service.commitStock(committed))
                .thenThrow(
                        new ItemProcessingException(
                                ItemProcessingException.ITEM_RESERVATION,
                                ItemProcessingException.ALREADY_COMMITTED,
                                committed.orderId().toString()
                        )
                );
        when(service.commitStock(released))
                .thenThrow(
                        new ItemProcessingException(
                                ItemProcessingException.ITEM_RESERVATION,
                                ItemProcessingException.ALREADY_RELEASED,
                                released.orderId().toString()
                        )
                );

        mvc.perform(put(URI + "/commit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(committed))
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("item_processing_error"))
                .andExpect(jsonPath("$.message").value("Reservation already committed -> 99"));

        mvc.perform(put(URI + "/commit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(released))
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("item_processing_error"))
                .andExpect(jsonPath("$.message").value("Reservation already released -> 98"));
    }
}
