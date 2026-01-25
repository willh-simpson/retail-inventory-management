package com.retail.inventory.order_service.application.service.inventory;

import com.retail.inventory.order_service.domain.model.document.inventory.ExceptionVersion;
import com.retail.inventory.order_service.domain.model.document.inventory.InventorySnapshot;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.InventorySnapshotRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class InventoryService extends SnapshotService<InventorySnapshot> {
    private final InventorySnapshotRepository snapshotRepo;

    public InventoryService(RestTemplateBuilder builder, InventorySnapshotRepository snapshotRepo) {
        super(builder);
        this.snapshotRepo = snapshotRepo;
    }

    @Override
    protected String getBaseUrl() {
        return super.getBaseUrl() + "inventory/";
    }

    @Retry(name = "inventoryServiceRetry")
    @CircuitBreaker(name = "inventoryServiceCircuitBreaker", fallbackMethod = "getFallback")
    public InventorySnapshot getInventoryByProductSku(String productSku) {
        // query local repo first
        Optional<InventorySnapshot> cached = snapshotRepo.findByProductSku(productSku);

        if (cached.isPresent()) {
            return cached.get();
        }

        // fallback to REST query if snapshot is missing
        InventorySnapshot inventory = rest.getForObject(getBaseUrl() + productSku, InventorySnapshot.class);

        if (inventory != null) {
            return snapshotRepo.save(inventory);
        } else {
            return InventorySnapshot.failure(productSku, ExceptionVersion.LOCAL_CACHE_FAILURE);
        }
    }

    // fallback if circuit breaker is OPEN or retries fail
    @Override
    public InventorySnapshot getFallback(String productSku, Throwable t) {
        try {
            return snapshotRepo.findByProductSku(productSku)
                    .orElse(InventorySnapshot.failure(productSku, ExceptionVersion.LOCAL_CACHE_FAILURE));
        } catch (Exception e) {
            return InventorySnapshot.failure(productSku, ExceptionVersion.SERVICE_FAILURE);
        }
    }
}
