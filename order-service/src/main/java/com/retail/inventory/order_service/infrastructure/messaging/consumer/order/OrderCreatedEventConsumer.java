package com.retail.inventory.order_service.infrastructure.messaging.consumer.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.order_service.domain.repository.event.EventVersionRepository;
import com.retail.inventory.order_service.domain.repository.event.ProcessedEventRepository;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.EventConsumer;
import com.retail.inventory.order_service.infrastructure.model.order.OrderCreatedEvent;
import com.retail.inventory.order_service.application.service.fulfillment.FulfillmentService;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class OrderCreatedEventConsumer extends EventConsumer {
    private final FulfillmentService fulfillmentService;
    private final ObjectMapper mapper;

    public OrderCreatedEventConsumer(
            EventVersionRepository evRepo,
            FulfillmentService fulfillmentService,
            ProcessedEventRepository processedRepo,
            ObjectMapper mapper
    ) {
        super(evRepo, processedRepo);

        this.fulfillmentService = fulfillmentService;
        this.mapper = mapper;
    }

    @Transactional
    @KafkaListener(
            topics = "${spring.kafka.topics.orderCreated}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onOrderCreated(ConsumerRecord<String, Envelope<OrderCreatedEvent>> record) {
        Envelope<OrderCreatedEvent> envelope = record.value();
        OrderCreatedEvent event = mapper.convertValue(envelope.getPayload(), OrderCreatedEvent.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate OrderCreatedEvent for order id={}, event id={}", event.orderId(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale OrderCreatedEvent for order id={}, event id={}", event.orderId(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        System.out.println("===================== CALLING FULFILLMENT SERVICE ======================");
        fulfillmentService.startFulfillment(event.orderId().toString());
        System.out.println("====================== RETURNED FROM FULFILLMENT =========================");

        saveEvent(envelope);
    }
}
