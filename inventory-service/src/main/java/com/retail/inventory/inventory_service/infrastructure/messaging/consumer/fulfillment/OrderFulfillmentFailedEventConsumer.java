package com.retail.inventory.inventory_service.infrastructure.messaging.consumer.fulfillment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.consumer.EventConsumer;
import com.retail.inventory.inventory_service.infrastructure.model.fulfillment.OrderFulfillmentFailedEvent;
import com.retail.inventory.inventory_service.application.service.InventoryService;
import com.retail.inventory.inventory_service.infrastructure.model.order.ReservationReleasedEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class OrderFulfillmentFailedEventConsumer extends EventConsumer {
    private final InventoryService inventoryService;
    private final ObjectMapper mapper;

    public OrderFulfillmentFailedEventConsumer(
            EventVersionRepository evRepo,
            ProcessedEventRepository processedRepo,
            InventoryService inventoryService,
            ObjectMapper mapper
    ) {
        super(evRepo, processedRepo);

        this.inventoryService = inventoryService;
        this.mapper = mapper;
    }

    @Transactional
    @KafkaListener(
            id = "orderFulfillmentFailedListener",
            topics = "${spring.kafka.topics.orderFulfillmentFailed}"
    )
    public void onFulfillmentFailed(ConsumerRecord<String, Envelope<OrderFulfillmentFailedEvent>> record) {
        Envelope<OrderFulfillmentFailedEvent> envelope = record.value();
        OrderFulfillmentFailedEvent event = mapper.convertValue(envelope.getPayload(), OrderFulfillmentFailedEvent.class);

        log.info("STARTING EXECUTION FOR OrderFulfillmentFailedEvent FOR order id={}, event id={}", event.orderId(), envelope.getEventId());

        if (isStale(envelope)) {
            log.info("Ignoring stale OrderFulfillmentFailedEvent for order id={}", event.orderId());
            return;
        }

        inventoryService.releaseReservation(event.orderId(), ReservationReleasedEvent.FAILED);
    }
}
