package com.retail.inventory.order_service.infrastructure.messaging.consumer.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.Envelope;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import com.retail.inventory.order_service.infrastructure.event.repository.EventVersionRepository;
import com.retail.inventory.order_service.infrastructure.event.repository.ProcessedEventRepository;
import com.retail.inventory.order_service.domain.repository.order.OrderRepository;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.EventConsumer;
import com.retail.inventory.order_service.infrastructure.model.order.ReservationReleasedEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
public class ReservationReleasedEventConsumer extends EventConsumer {
    private final OrderRepository orderRepo;
    private final ObjectMapper mapper;

    public ReservationReleasedEventConsumer(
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
            topics = "${spring.kafka.topics.reservationReleased}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onReservationReleased(ConsumerRecord<String, Envelope<ReservationReleasedEvent>> record) {
        Envelope<ReservationReleasedEvent> envelope = record.value();
        ReservationReleasedEvent event = mapper.convertValue(envelope.getPayload(), ReservationReleasedEvent.class);

        if (isDuplicate(envelope.getEventId())) {
            log.info("Ignoring duplicate ReservationReleasedEvent for order id={}, event id={}", event.orderId(), envelope.getEventId());

            return;
        }

        if (isStale(envelope)) {
            log.info("Ignoring stale ReservationReleasedEvent for order id={}, event id={}", event.orderId(), envelope.getEventId());

            saveEvent(envelope);

            return;
        }

        Order order = orderRepo.findById(event.orderId())
                .orElseThrow(() ->
                        new RuntimeException("Order not found")
                );

        if (event.reason().equals(ReservationReleasedEvent.CANCELLED)) {
            order.setStatus(OrderStatus.CANCELLED);
        } else {
            order.setStatus(OrderStatus.FULFILLMENT_FAILED);
        }

        orderRepo.save(order);

        saveEvent(envelope);
    }
}
