package com.retail.inventory.order_service.application.service.order;

import com.retail.inventory.order_service.infrastructure.model.order.OrderCreatedEvent;
import com.retail.inventory.order_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.order_service.api.dto.order.response.ReservationResponse;
import com.retail.inventory.order_service.domain.exception.RetryException;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.OrderRetry;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import com.retail.inventory.order_service.domain.repository.order.OrderRepository;
import com.retail.inventory.order_service.domain.repository.order.RetryRepository;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RetryService {
    private final RetryRepository retryRepo;
    private final OrderRepository orderRepo;
    private final ReservationService resService;
    private final OrderCreatedEventProducer eventProducer;

    private static final int BATCH_SIZE = 20;
    private static final int MAX_ATTEMPTS = 5;

    public RetryService(RetryRepository retryRepo, OrderRepository orderRepo, ReservationService resService, OrderCreatedEventProducer eventProducer) {
        this.retryRepo = retryRepo;
        this.orderRepo = orderRepo;
        this.resService = resService;
        this.eventProducer = eventProducer;
    }

    @Transactional
    @Scheduled(fixedDelayString = "${retries.process.interval:30000}")
    public void processRetries() {
        List<OrderRetry> retries = retryRepo.findBatchForProcessing(MAX_ATTEMPTS, PageRequest.of(0, BATCH_SIZE));

        for (OrderRetry retry : retries) {
            processSingleRetry(retry);
        }
    }

    private void processSingleRetry(OrderRetry retry) {
        Order order = orderRepo.findById(retry.getOrder().getId())
                .orElseThrow(() -> new RetryException(RetryException.ORIGIN_ORDER_NOT_FOUND));

        // confirmed order shouldn't be reprocessed
        if (order.getStatus() == OrderStatus.CONFIRMED) {
            retryRepo.delete(retry);

            return;
        }

        ReservationResponse result = resService.reserve(new ReservationRequest(order.getItems()));
        switch (result.status()) {
            case SUCCESS -> {
                confirmOrder(order);
                retryRepo.delete(retry);
            }

            // business failure should not allow for future retries. order itself is invalid
            case FAILURE ->
                retryRepo.delete(retry);

            case ERROR -> {
                retry.incrementCount();
                retryRepo.save(retry);
            }
        }
    }

    private void confirmOrder(Order order) {
        order.setStatus(OrderStatus.CONFIRMED);

        // idempotency guard
        if (!order.isCreatedAndPublished()) {
            eventProducer.publish(OrderCreatedEvent.fromEntity(order));
            order.setCreatedAndPublished(true);
        }

        orderRepo.save(order);
    }
}
