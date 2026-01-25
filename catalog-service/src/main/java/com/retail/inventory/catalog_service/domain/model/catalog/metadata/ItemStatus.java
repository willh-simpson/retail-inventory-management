package com.retail.inventory.catalog_service.domain.model.catalog.metadata;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
public class ItemStatus {
    @Setter
    private ActiveStatus status;
    @Setter
    private StatusReason reason;
    @Setter
    private StatusDetails details;
    private Instant lastUpdated;

    public ItemStatus(ActiveStatus status, StatusReason reason, StatusDetails details) {
        this.status = status;
        this.reason = reason;
        this.details = details;
        this.lastUpdated = Instant.now();
    }

    public void update() {
        lastUpdated = Instant.now();
    }
}
