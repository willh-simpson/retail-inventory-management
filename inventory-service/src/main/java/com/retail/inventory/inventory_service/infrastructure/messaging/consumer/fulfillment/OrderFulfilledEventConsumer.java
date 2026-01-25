package com.retail.inventory.inventory_service.infrastructure.messaging.consumer.fulfillment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.inventory_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.inventory_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.consumer.EventConsumer;
import com.retail.inventory.inventory_service.infrastructure.model.fulfillment.OrderFulfilledEvent;
import com.retail.inventory.inventory_service.api.dto.order.request.CommitRequest;
import com.retail.inventory.inventory_service.application.service.InventoryService;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class OrderFulfilledEventConsumer extends EventConsumer {
    private final InventoryService inventoryService;
    private final ObjectMapper mapper;

    public OrderFulfilledEventConsumer(
            EventVersionRepository evRepo,
            InventoryService inventoryService,
            ProcessedEventRepository processedRepo,
            ObjectMapper mapper
    ) {
        super(evRepo, processedRepo);

        this.inventoryService = inventoryService;
        this.mapper = mapper;
    }

    @Transactional
    @KafkaListener(
            id = "orderFulfilledListener",
            topics = "${spring.kafka.topics.orderFulfilled}"
    )
    public void onOrderFulfilled(ConsumerRecord<String, Envelope<OrderFulfilledEvent>> record) {
        Envelope<OrderFulfilledEvent> envelope = record.value();
        OrderFulfilledEvent event = mapper.convertValue(envelope.getPayload(), OrderFulfilledEvent.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate OrderFulfilledEvent for order id={}, event id={}", event.orderId(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale OrderFulfilledEvent for order id={}, event id={}", event.orderId(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        log.info("EXECUTING COMMIT FOR ORDER ID = {}, EVENT ID = {}", event.orderId(), envelope.getEventId());

        CommitRequest req = new CommitRequest(
                event.orderId(),
                event.items().stream()
                        .map(item ->
                                new CommitRequest.CommitLineItem(
                                        item.sku(),
                                        item.quantity()
                                )
                        ).toList()
        );

        inventoryService.commitStock(req);

        saveEvent(envelope);
    }
}
