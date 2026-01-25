package com.retail.inventory.order_service.infrastructure.event.model;

import com.retail.inventory.common.messaging.model.EventType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Table(
        name = "outbox_events",
        indexes = {
                @Index(name = "idx_outbox_status", columnList = "status"),
                @Index(name = "idx_outbox_aggregate", columnList = "aggregate_key")
        }
)
public class OutboxEvent {
    @Id
    @Column(name = "id", nullable = false, length = 36)
    private String id;

    @Column(name = "aggregate_key", nullable = false)
    private String aggregateKey;
    @Column(name = "topic", nullable = false)
    private String topic;
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private EventType eventType;
    @Lob
    @Column(name = "payload", nullable = false)
    private String payload;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OutboxStatus status;
    @Setter
    @Column(name = "attempts", nullable = false)
    private int attempts;

    public OutboxEvent(String aggregateKey, String topic, EventType eventType, String payload) {
        this.id = UUID.randomUUID().toString();
        this.aggregateKey = aggregateKey;
        this.topic = topic;
        this.eventType = eventType;
        this.payload = payload;
        this.createdAt = Instant.now();
        this.status = OutboxStatus.PENDING;
        this.attempts = 0;
    }
}
