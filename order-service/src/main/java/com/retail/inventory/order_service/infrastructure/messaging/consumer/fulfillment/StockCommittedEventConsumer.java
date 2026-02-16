package com.retail.inventory.order_service.infrastructure.messaging.consumer.fulfillment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import com.retail.inventory.order_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.order_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.order_service.domain.repository.order.OrderRepository;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.EventConsumer;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.StockCommittedEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class StockCommittedEventConsumer extends EventConsumer {
    private final OrderRepository orderRepo;
    private final ObjectMapper mapper;

    public StockCommittedEventConsumer(
            EventVersionRepository evRepo,
            OrderRepository orderRepo,
            ProcessedEventRepository processedRepo,
            ObjectMapper mapper
    ) {
        super(evRepo, processedRepo);

        this.orderRepo = orderRepo;
        this.mapper = mapper;
    }

    @Transactional
    @KafkaListener(
            topics = "${spring.kafka.topics.stockCommitted}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onStockCommitted(ConsumerRecord<String, Envelope<StockCommittedEvent>> record) {
        Envelope<StockCommittedEvent> envelope = record.value();
        StockCommittedEvent event = mapper.convertValue(envelope.getPayload(), StockCommittedEvent.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate StockCommittedEvent for order id={}, event id={}", event.orderId(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale StockCommittedEvent for order id={}, event id={}", event.orderId(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        Order order = orderRepo.findById(event.orderId())
                .orElseThrow(() ->
                        new RuntimeException("Order not found")
                );
        order.setStatus(OrderStatus.COMPLETED);

        orderRepo.save(order);

        saveEvent(envelope);
    }
}
