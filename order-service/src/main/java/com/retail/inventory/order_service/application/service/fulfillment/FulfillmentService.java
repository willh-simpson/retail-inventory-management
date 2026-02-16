package com.retail.inventory.order_service.application.service.fulfillment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.order_service.api.dto.fulfillment.response.FulfillmentResult;
import com.retail.inventory.order_service.domain.exception.fulfillment.FulfillmentProcessingException;
import com.retail.inventory.order_service.infrastructure.event.model.OutboxEvent;
import com.retail.inventory.order_service.domain.model.order.OrderStatusHistory;
import com.retail.inventory.order_service.infrastructure.event.repository.OutboxEventRepository;
import com.retail.inventory.order_service.domain.repository.order.OrderStatusHistoryRepository;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.OrderFulfilledEvent;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.OrderFulfillmentFailedEvent;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import com.retail.inventory.order_service.domain.model.document.fulfillment.FulfillmentSnapshot;
import com.retail.inventory.order_service.domain.repository.order.OrderRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.fulfillment.FulfillmentSnapshotRepository;
import com.retail.inventory.order_service.infrastructure.messaging.producer.fulfillment.OrderFulfilledEventProducer;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class FulfillmentService {
    private final FulfillmentProcessor processor;

    private final FulfillmentSnapshotRepository fulfillmentRepo;
    private final OrderRepository orderRepo;
    private final OrderStatusHistoryRepository historyRepo;
    private final OutboxEventRepository outboxRepo;

    private final OrderFulfilledEventProducer eventProducer;

    private final ObjectMapper mapper;

    public FulfillmentService(
            FulfillmentProcessor processor,
            FulfillmentSnapshotRepository fulfillmentRepo,
            OrderRepository orderRepo,
            OrderStatusHistoryRepository historyRepo,
            OutboxEventRepository outboxRepo,
            OrderFulfilledEventProducer eventProducer,
            ObjectMapper mapper
    ) {
        this.processor = processor;
        this.fulfillmentRepo = fulfillmentRepo;
        this.orderRepo = orderRepo;
        this.historyRepo = historyRepo;
        this.outboxRepo = outboxRepo;
        this.eventProducer = eventProducer;
        this.mapper = mapper;
    }

    @Transactional
    public void startFulfillment(String orderId) {
        Order order = orderRepo.findById(Long.valueOf(orderId))
                .orElseThrow(() -> new RuntimeException("Order not found"));

        // validate order is CONFIRMED
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new FulfillmentProcessingException(FulfillmentProcessingException.ORDER_NOT_CONFIRMED);
        }

        try {
            // transition CONFIRMED -> FULFILLMENT_STARTED
            Map<String, Object> startPayload = Map.of(
                    "order_id", order.getId(),
                    "started_at", Instant.now().toString()
            );

            recordTransition(
                    order,
                    OrderStatus.CONFIRMED,
                    OrderStatus.FULFILLMENT_STARTED,
                    null,
                    startPayload,
                    "orders.fulfillment.started",
                    EventType.ORDER_FULFILLMENT_STARTED
            );

            order.setStatus(OrderStatus.FULFILLMENT_STARTED);
            orderRepo.save(order);

            FulfillmentSnapshot snapshot = new FulfillmentSnapshot(
                    orderId,
                    order.getStatus().toString(),
                    order.getItems()
                            .stream()
                            .map(item ->
                                    new FulfillmentSnapshot.FulfillmentItemSnapshot(
                                            item.getSku(),
                                            item.getQuantity(),
                                            item.getPrice(),
                                            item.getTotal()
                                    )
                            )
                            .toList(),
                    Map.of("source", "OrderService")
            );
            fulfillmentRepo.save(snapshot);

            // process fulfillment
            FulfillmentResult result = processor.process(order);

            // next transition step
            OrderStatus nextStatus = result.successful()
                    ? OrderStatus.FULFILLMENT_PROCESSED
                    : OrderStatus.FULFILLMENT_FAILED;
            recordTransition(
                    order,
                    OrderStatus.FULFILLMENT_STARTED,
                    nextStatus,
                    snapshot,
                    result.successful()
                            ? new OrderFulfilledEvent(orderId, snapshot.getId())
                            : new OrderFulfillmentFailedEvent(orderId, result.failureReason()),
                    result.successful()
                            ? "orders.fulfilled"
                            : "orders.fulfillment.failed",
                    result.successful()
                            ? EventType.ORDER_FULFILLED
                            : EventType.ORDER_FULFILLMENT_FAILED
            );

            order.setStatus(nextStatus);
            orderRepo.save(order);
            orderRepo.flush();

            snapshot.process(order.getStatus(), result);
            fulfillmentRepo.save(snapshot);

            // publish event
            if (result.successful()) {
                eventProducer.publish(
                        new OrderFulfilledEvent(orderId, snapshot.getId())
                );
            } else {
                eventProducer.publish(
                        new OrderFulfillmentFailedEvent(orderId, result.failureReason())
                );
            }
        } catch (Exception e) {
            // mark as failed + publish fallback event
            order.setStatus(OrderStatus.FULFILLMENT_FAILED);
            orderRepo.save(order);

            eventProducer.publish(
                    new OrderFulfillmentFailedEvent(orderId, "Unexpected error: " + e.getMessage())
            );

            throw new FulfillmentProcessingException(
                    FulfillmentProcessingException.FULFILLMENT_FAILED + orderId,
                    e
            );
        }
    }

    public void recordTransition(
            Order order,
            OrderStatus previousStatus,
            OrderStatus nextStatus,
            FulfillmentSnapshot snapshot,
            Object kafkaPayload,
            String kafkaTopic,
            EventType eventType
    ) {
        try {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("snapshot_id", snapshot == null ? "null" : snapshot.getId());
            metadata.put("timestamp", snapshot == null ? "null" : snapshot.getTimestamp());
            metadata.put("items", snapshot == null || snapshot.getItems() == null ? "null" : snapshot.getItems());
            metadata.put("snapshot_metadata", snapshot == null ? "null" : snapshot.getMetadata());
            metadata.put("processor_step", nextStatus.name());

            // write status transition
            historyRepo.save(
                    new OrderStatusHistory(
                            order.getId(),
                            previousStatus,
                            nextStatus,
                            metadata
                    )
            );

            // write to outbox table
            outboxRepo.save(
                    new OutboxEvent(
                            UUID.randomUUID().toString(),
                            kafkaTopic,
                            eventType,
                            mapper.writeValueAsString(
                                    kafkaPayload == null ? Map.of("event", "FULFILLMENT_STARTED") : kafkaPayload
                            )
                    )
            );
        } catch (Exception e) {
            throw new FulfillmentProcessingException(
                    FulfillmentProcessingException.RECORD_TRANSITION_FAILED,
                    e
            );
        }
    }
}
