package com.retail.inventory.order_service.infrastructure.event.model;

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

    // aggregate type constants
    public static final String ORDER_CREATED = "ORDER_CREATED";

    public static final String ORDER_FULFILLED = "ORDER_FULFILLED";
    public static final String ORDER_FULFILLMENT_FAILED = "ORDER_FULFILLMENT_FAILED";

    public static final String OUTBOX_EVENT = "OUTBOX_EVENT";

    public EventVersion(String aggregateType, String aggregateKey, Long version) {
        this.aggregateKey = makeAggregateKey(aggregateType, aggregateKey);
        this.version = version;
    }

    /**
     * Envelope.aggregateKey already contains type + key.
     * incoming kafka messages with events not yet saved to EventVersion repo can be created here
     * using envelope's information.
     *
     * @param envelope payload wrapper containing event information
     */
    public EventVersion(Envelope<?> envelope) {
        this.aggregateKey = envelope.getAggregateKey();
        this.version = envelope.getVersion();
    }

    public static String makeAggregateKey(String aggregateType, String aggregateKey) {
        return aggregateType + ":" + aggregateKey;
    }
}
