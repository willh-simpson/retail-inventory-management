package com.retail.inventory.order_service.infrastructure.messaging.consumer.fulfillment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import com.retail.inventory.order_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.order_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.order_service.domain.repository.order.OrderRepository;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.EventConsumer;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.StockCommitmentFailedEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class StockCommitmentFailedEventConsumer extends EventConsumer {
    private final OrderRepository orderRepo;
    private final ObjectMapper mapper;

    public StockCommitmentFailedEventConsumer(
            EventVersionRepository evRepo,
            ProcessedEventRepository processedRepo,
            OrderRepository orderRepo,
            ObjectMapper mapper
    ) {
        super(evRepo, processedRepo);

        this.orderRepo = orderRepo;
        this.mapper = mapper;
    }

    @Transactional
    @KafkaListener(
            topics = "${spring.kafka.topics.stockCommitmentFailed}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onStockCommitmentFailed(ConsumerRecord<String, Envelope<StockCommitmentFailedEvent>> record) {
        Envelope<StockCommitmentFailedEvent> envelope = record.value();
        StockCommitmentFailedEvent event = mapper.convertValue(envelope.getPayload(), StockCommitmentFailedEvent.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate StockCommitmentFailedEvent for order id={}, event id={}", event.orderId(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale StockCommitmentFailedEvent for order id={}, event id={}", event.orderId(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        Order order = orderRepo.findById(event.orderId())
                .orElseThrow(() ->
                        new RuntimeException("Order not found")
                );
        order.setStatus(OrderStatus.FULFILLMENT_FAILED);

        orderRepo.save(order);

        saveEvent(envelope);
    }
}
