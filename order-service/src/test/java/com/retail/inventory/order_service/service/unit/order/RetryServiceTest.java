package com.retail.inventory.order_service.service.unit.order;

import com.retail.inventory.order_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.order_service.api.dto.order.response.ReservationResponse;
import com.retail.inventory.order_service.application.service.order.ReservationService;
import com.retail.inventory.order_service.application.service.order.RetryService;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.OrderItem;
import com.retail.inventory.order_service.domain.model.order.OrderRetry;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import com.retail.inventory.order_service.domain.repository.order.OrderRepository;
import com.retail.inventory.order_service.domain.repository.order.RetryRepository;
import com.retail.inventory.order_service.infrastructure.model.order.OrderCreatedEvent;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RetryServiceTest {
    @Mock
    private RetryRepository retryRepo;
    @Mock
    private OrderRepository orderRepo;
    @Mock
    private ReservationService resService;
    @Mock
    private OrderCreatedEventProducer eventProducer;

    @InjectMocks
    private RetryService retryService;

    private Order order() {
        return new Order(
                OrderStatus.PENDING_RETRY,
                new ArrayList<>(
                        List.of(
                                new OrderItem(
                                        "00589837",
                                        5,
                                        9.99
                                ),
                                new OrderItem(
                                        "00010001",
                                        4,
                                        19.99
                                )
                        )
                )
        );
    }

    private OrderRetry retry() {
        return new OrderRetry(
                order(),
                Instant.now()
        );
    }

    @Test
    void processRetries_success() {
        Order order = order();
        OrderRetry retry = retry();

        when(retryRepo.findBatchForProcessing(anyInt(), any(Pageable.class)))
                .thenReturn(List.of(retry));
        when(orderRepo.findById(order.getId()))
                .thenReturn(Optional.of(order));
        when(resService.reserve(any(ReservationRequest.class)))
                .thenReturn(ReservationResponse.success());

        retryService.processRetries();

        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        verify(orderRepo).save(order);
        verify(eventProducer).publish(any(OrderCreatedEvent.class));
        verify(retryRepo).delete(retry);
        verify(retryRepo, never()).save(retry);
    }

    @Test
    void processRetries_failure_increments() {
        Order order = order();
        OrderRetry retry = retry();
        long initialCount = retry.getRetryCount();

        when(retryRepo.findBatchForProcessing(anyInt(), any(Pageable.class)))
                .thenReturn(List.of(retry));
        when(orderRepo.findById(order.getId()))
                .thenReturn(Optional.of(order));
        when(resService.reserve(any(ReservationRequest.class)))
                .thenReturn(ReservationResponse.error("Unexpected error"));

        retryService.processRetries();

        assertEquals(initialCount + 1, retry.getRetryCount());
        verify(retryRepo).save(retry);
        verify(retryRepo, never()).delete(retry);
        verify(eventProducer, never()).publish(any());
    }

    @Test
    void processRetries_failure_deletesRetry() {
        Order order = order();
        OrderRetry retry = retry();
        long initialCount = retry.getRetryCount();

        when(retryRepo.findBatchForProcessing(anyInt(), any(Pageable.class)))
                .thenReturn(List.of(retry));
        when(orderRepo.findById(order.getId()))
                .thenReturn(Optional.of(order));
        when(resService.reserve(any(ReservationRequest.class)))
                .thenReturn(ReservationResponse.failure("Out of stock"));

        retryService.processRetries();

        verify(retryRepo).delete(retry);
        verify(eventProducer, never()).publish(any());
    }
}
