package com.retail.inventory.catalog_service.domain.model.catalog.metadata;

import lombok.*;

import java.time.Instant;

@Setter
@Getter
@Builder
public class StatusDetails {
    private String message;
    private Instant expectedAvailabilityDate;
    private String availabilityWindow;
    private String additionalNotes;

    public static final String AVAILABLE = "In stock";
}
