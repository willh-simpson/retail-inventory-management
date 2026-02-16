package com.retail.inventory.warehouse_service.infrastructure.event.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "processed_event")
public class ProcessedEvent {
    @Id
    @Column(name = "event_id", nullable = false)
    private String eventId;

    @Setter
    @Column(name = "event_type", nullable = false)
    private String eventType;
    @Setter
    @Column(name = "aggregate_key", nullable = false)
    private String aggregateKey;
    @Setter
    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    public ProcessedEvent(String eventId, String eventType, String aggregateKey) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.aggregateKey = aggregateKey;
        this.processedAt = Instant.now();
    }
}
