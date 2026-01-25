package com.retail.inventory.catalog_service.infrastructure.event.model;

import com.retail.inventory.common.messaging.Envelope;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "event_versions")
public class EventVersion {
    @Id
    @Column(name = "aggregate_key", nullable = false)
    private String aggregateKey;

    @Setter
    @Column(name = "version", nullable = false)
    private Long version;

    public EventVersion(String aggregateType, String aggregateKey, Long version) {
        this.aggregateKey = makeAggregateKey(aggregateType, aggregateKey);
        this.version = version;
    }

    public EventVersion(Envelope<?> envelope) {
        this.aggregateKey = envelope.getAggregateKey();
        this.version = envelope.getVersion();
    }

    public static String makeAggregateKey(String aggregateType, String aggregateKey) {
        return aggregateType + ":" + aggregateKey;
    }
}
