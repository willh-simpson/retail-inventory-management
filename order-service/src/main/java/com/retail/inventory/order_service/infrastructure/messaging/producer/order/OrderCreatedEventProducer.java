package com.retail.inventory.order_service.infrastructure.messaging.producer.order;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.order_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.order_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.order_service.infrastructure.model.order.OrderCreatedEvent;
import com.retail.inventory.order_service.infrastructure.messaging.producer.EventProducer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
public class OrderCreatedEventProducer extends EventProducer {
    private final KafkaTemplate<String, Envelope<?>> kafka;

    @Value("${spring.kafka.topics.orderCreated}")
    private String topic;

    public OrderCreatedEventProducer(KafkaTemplate<String, Envelope<?>> kafka, EventVersionRepository evRepo) {
        super(evRepo);
        this.kafka = kafka;
    }

    @Transactional
    public void publish(OrderCreatedEvent order) {
        EventLineItem event = incrementVersion(EventVersion.ORDER_CREATED, order.orderId().toString());

        Envelope<OrderCreatedEvent> envelope = new Envelope<>(
                UUID.randomUUID().toString(),
                EventType.ORDER_CREATED,
                event.aggregateKey(),
                event.version(),
                Instant.now(),
                order
        );

        kafka.send(topic, order.orderId().toString(), envelope);
    }
}
