package com.retail.inventory.order_service.infrastructure.client;

import com.retail.inventory.order_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.order_service.api.dto.order.response.ReservationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
        name = "inventory-service",
        //url = "http://localhost:8081/api/inventory"
        url = "${inventory.service.url}"
)
public interface InventoryClient {
    @PutMapping("/reserve")
    ReservationResponse reserve(@RequestBody ReservationRequest req);
}
