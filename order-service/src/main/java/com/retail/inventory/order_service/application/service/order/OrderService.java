package com.retail.inventory.order_service.application.service.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.inventory.order_service.api.dto.order.response.OrderStatusResponse;
import com.retail.inventory.order_service.application.service.inventory.ProductService;
import com.retail.inventory.order_service.domain.model.order.*;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import com.retail.inventory.order_service.domain.repository.order.OrderStatusHistoryRepository;
import com.retail.inventory.order_service.domain.repository.order.RetryRepository;
import com.retail.inventory.order_service.infrastructure.model.order.OrderCreatedEvent;
import com.retail.inventory.order_service.api.dto.order.request.OrderRequest;
import com.retail.inventory.order_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.order_service.api.dto.order.response.ReservationResponse;
import com.retail.inventory.order_service.domain.exception.ReservationFailedException;
import com.retail.inventory.order_service.domain.exception.ValidationException;
import com.retail.inventory.order_service.domain.model.document.inventory.ProductSnapshot;
import com.retail.inventory.order_service.domain.repository.order.OrderRepository;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {
    private final OrderRepository orderRepo;
    private final RetryRepository retryRepo;
    private final OrderStatusHistoryRepository statusHistoryRepo;

    private final ReservationService resService;
    private final ProductService proService;

    private final OrderCreatedEventProducer eventProducer;

    private final ObjectMapper mapper;

    public OrderService(
            OrderRepository orderRepo,
            RetryRepository retryRepo,
            OrderStatusHistoryRepository statusHistoryRepo,
            ReservationService resService,
            ProductService proService,
            OrderCreatedEventProducer eventProducer,
            ObjectMapper mapper
    ) {
        this.orderRepo = orderRepo;
        this.retryRepo = retryRepo;
        this.statusHistoryRepo = statusHistoryRepo;
        this.resService = resService;
        this.proService = proService;
        this.eventProducer = eventProducer;
        this.mapper = mapper;
    }

    private void validate(OrderRequest req) {
        if (req == null || req.items() == null || req.items().isEmpty()) {
            throw new ValidationException(ValidationException.Message.NO_ITEMS);
        }

        for (OrderRequest.OrderItemRequest item : req.items()) {
            if (item.sku() == null || item.sku().isBlank()) {
                throw new ValidationException(ValidationException.Message.MISSING_SKU);
            }

            if (item.quantity() <= 0) {
                throw new ValidationException(
                        ValidationException.Message.INVALID_QUANTITY,
                        " -> " + item.sku() + ": " + item.quantity()
                );
            }
        }
    }

    private double getTotal(List<OrderItem> items) {
        return items.stream()
                .mapToDouble(i -> i.getPrice() * i.getQuantity())
                .sum();
    }

    public Order getById(Long id) {
        return orderRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
    }

    @Transactional
    public Order createOrder(OrderRequest req) {
        validate(req);

        // validate and enrich products from ProductService
        List<OrderItem> items = req.items()
                .stream()
                .map(dto -> {
                    ProductSnapshot snapshot = proService.getProductBySku(dto.sku());

                    return new OrderItem(
                            snapshot.getSku(),
                            dto.quantity(),
                            snapshot.getPrice()
                    );
                })
                .toList();

        ReservationResponse result = resService.reserve(new ReservationRequest(items));

        return switch (result.status()) {
            case SUCCESS -> {
                Order order = new Order(
                        OrderStatus.CONFIRMED,
                        items
                );

                items.forEach(i -> i.setOrder(order));
                order.setTotal(getTotal(items));

                Order saved = orderRepo.save(order);

                // idempotency guard
                if (!saved.isCreatedAndPublished()) {
                    eventProducer.publish(OrderCreatedEvent.fromEntity(saved));
                    saved.setCreatedAndPublished(true);
                }

                saved = orderRepo.save(saved);

                yield saved;
            }

            case FAILURE -> throw new ReservationFailedException(result.message());

            case ERROR -> {
                // queue order for retry
                Order order = new Order(
                        OrderStatus.PENDING_RETRY,
                        items
                );
                items.forEach(i -> i.setOrder(order));
                order.setTotal(getTotal(items));

                Order saved = orderRepo.save(order);

                // retries are persisted here. RetryService only processes saved order retries
                retryRepo.save(
                        new OrderRetry(
                                saved,
                                Instant.now()
                        )
                );

                yield saved;
            }
        };
    }

    public OrderStatusResponse getOrderStatus(Long orderId) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        List<OrderStatusHistory> history = statusHistoryRepo.findByOrderIdOrderByTimestampAsc(orderId);
        List<OrderStatusResponse.StatusHistoryItem> historyItems = history
                .stream()
                .map(h ->
                        new OrderStatusResponse.StatusHistoryItem(
                                h.getPreviousStatus(),
                                h.getNewStatus(),
                                h.getTimestamp()
                        )
                )
                .toList();

        return new OrderStatusResponse(
                orderId,
                order.getStatus(),
                historyItems
        );
    }

    @Transactional
    public void updateOrderStatus(Long orderId, OrderStatus newStatus) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        OrderStatus previous = order.getStatus();

        // ignore if states are identical
        if (previous == newStatus)
            return;

        order.setStatus(newStatus);
        orderRepo.save(order);

        Map<String, Object> metadata = new HashMap<>();
        try {
            metadata.put("source", "OrderService.updateOrderStatus()");
        } catch (Exception e) {
            metadata = OrderStatusHistory.EMPTY_METADATA;
        }

        // record transition
        statusHistoryRepo.save(
                new OrderStatusHistory(
                        orderId,
                        previous,
                        newStatus,
                        metadata
                )
        );
    }
}
