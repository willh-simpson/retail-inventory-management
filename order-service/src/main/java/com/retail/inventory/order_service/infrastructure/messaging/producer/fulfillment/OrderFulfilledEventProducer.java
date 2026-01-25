package com.retail.inventory.order_service.infrastructure.messaging.producer.fulfillment;

import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.order_service.infrastructure.event.model.EventVersion;
import com.retail.inventory.order_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.OrderFulfilledEvent;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.OrderFulfillmentFailedEvent;
import com.retail.inventory.order_service.infrastructure.messaging.producer.EventProducer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Component
public class OrderFulfilledEventProducer extends EventProducer {
    private final KafkaTemplate<String, Envelope<?>> kafka;

    @Value("${spring.kafka.topics.orderFulfilled}")
    private String successTopic;
    @Value("${spring.kafka.topics.orderFulfillmentFailed}")
    private String failTopic;

    public OrderFulfilledEventProducer(KafkaTemplate<String, Envelope<?>> kafka, EventVersionRepository evRepo) {
        super(evRepo);
        this.kafka = kafka;
    }

    private <T> Envelope<T> buildEnvelope(EventType eventType, EventLineItem eventVersion, T payload) {
        return new Envelope<>(
                UUID.randomUUID().toString(),
                eventType,
                eventVersion.aggregateKey(),
                eventVersion.version(),
                Instant.now(),
                payload
        );
    }

    @Transactional
    public void publish(OrderFulfilledEvent event) {
        String aggregateKey = event.orderId();
        EventLineItem eventVersion = incrementVersion(EventVersion.ORDER_FULFILLED, aggregateKey);

        kafka.send(successTopic, aggregateKey, buildEnvelope(EventType.ORDER_FULFILLED, eventVersion, event));
    }

    @Transactional
    public void publish(OrderFulfillmentFailedEvent event) {
        String aggregateKey = event.orderId();
        EventLineItem eventVersion = incrementVersion(EventVersion.ORDER_FULFILLMENT_FAILED, aggregateKey);

        kafka.send(failTopic, aggregateKey, buildEnvelope(EventType.ORDER_FULFILLMENT_FAILED, eventVersion, event));
    }
}
