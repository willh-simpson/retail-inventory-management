package com.retail.inventory.inventory_service.infrastructure.messaging.producer.order;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.EventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.order.ReservationReleasedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
public class ReservationReleasedEventProducer extends EventProducer {
    private final KafkaTemplate<String, Envelope<?>> kafka;

    @Value("${spring.kafka.topics.reservationReleased}")
    private String topic;

    public ReservationReleasedEventProducer(
            KafkaTemplate<String, Envelope<?>> kafka,
            EventVersionRepository evRepo
    ) {
        super(evRepo);
        this.kafka = kafka;
    }

    @Transactional
    public void publish(Long orderId, String reason) {
        EventLineItem event = incrementVersion(EventVersion.RESERVATION_RELEASED, orderId.toString());

        Envelope<ReservationReleasedEvent> envelope = new Envelope<>(
                UUID.randomUUID().toString(),
                EventType.INVENTORY_RESERVATION_RELEASED,
                event.aggregateKey(),
                event.version(),
                Instant.now(),
                new ReservationReleasedEvent(
                        orderId,
                        reason
                )
        );

        kafka.send(topic, orderId.toString(), envelope);
    }
}
