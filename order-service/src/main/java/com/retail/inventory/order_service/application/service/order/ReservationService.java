package com.retail.inventory.order_service.application.service.order;

import com.retail.inventory.order_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.order_service.api.dto.order.response.ReservationResponse;
import com.retail.inventory.order_service.infrastructure.client.InventoryClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ReservationService implements ReservationTemplate {
    private final InventoryClient inventoryClient;

    public ReservationService(InventoryClient inventoryClient) {
        this.inventoryClient = inventoryClient;
    }

    @Override
    @Retry(
            name = "inventoryReservationRetry",
            fallbackMethod = "reserveFallback"
    )
    @CircuitBreaker(
            name = "inventoryReservationCircuitBreaker",
            fallbackMethod = "reserveFallback"
    )
    public ReservationResponse reserve(ReservationRequest req) {
        log.info("Attempting inventory reservation for {}", req.toString());

        return inventoryClient.reserve(req);
    }

    private ReservationResponse reserveFallback(
            ReservationRequest req,
            Throwable ex
    ) {
        log.error("Inventory reservation failed, fallback triggered", ex);

        return ReservationResponse.error("Inventory service is currently unavailable");
    }
}
