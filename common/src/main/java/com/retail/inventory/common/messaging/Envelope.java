package com.retail.inventory.common.messaging;

import com.retail.inventory.common.messaging.model.EventType;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;

@Setter
@Getter
@Builder
@ToString
public class Envelope<T> {
    private String eventId;
    private EventType eventType;
    private String aggregateKey;
    private Long version;
    private Instant timestamp;
    private T payload;

    public Envelope() {

    }

    public Envelope(String eventId, EventType eventType, String aggregateKey, Long version, Instant timestamp, T payload) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.aggregateKey = aggregateKey;
        this.version = version;
        this.timestamp = timestamp;
        this.payload = payload;
    }
}
