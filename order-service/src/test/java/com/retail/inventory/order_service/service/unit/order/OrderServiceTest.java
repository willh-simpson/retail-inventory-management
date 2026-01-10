package com.retail.inventory.order_service.service.unit.order;

import com.retail.inventory.order_service.api.dto.order.request.OrderRequest;
import com.retail.inventory.order_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.order_service.api.dto.order.response.ReservationResponse;
import com.retail.inventory.order_service.application.service.inventory.ProductService;
import com.retail.inventory.order_service.application.service.order.OrderService;
import com.retail.inventory.order_service.application.service.order.ReservationService;
import com.retail.inventory.order_service.domain.exception.ReservationFailedException;
import com.retail.inventory.order_service.domain.exception.ValidationException;
import com.retail.inventory.order_service.domain.model.document.inventory.ProductSnapshot;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.OrderItem;
import com.retail.inventory.order_service.domain.model.order.OrderStatus;
import com.retail.inventory.order_service.domain.repository.order.OrderRepository;
import com.retail.inventory.order_service.domain.repository.order.RetryRepository;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {
    @Mock
    private OrderRepository orderRepo;
    @Mock
    private ProductService proService;
    @Mock
    private ReservationService resService;
    @Mock
    private OrderCreatedEventProducer eventProducer;
    @Mock
    private RetryRepository retryRepo;

    @InjectMocks
    private OrderService orderService;

    private OrderRequest validRequest;

    @BeforeEach
    void setup() {
        validRequest = new OrderRequest(
                new ArrayList<>(
                        List.of(
                                new OrderRequest.OrderItemRequest(
                                        "00589837",
                                        5
                                ),
                                new OrderRequest.OrderItemRequest(
                                        "00010001",
                                        4
                                )
                        )
                )
        );
    }

    private void mockProducts() {
        when(proService.getProductBySku("00589837"))
                .thenReturn(
                        new ProductSnapshot(
                                "00589837",
                                "pro 1",
                                "test desc",
                                9.99,
                                Map.of(
                                        "category", "cat"
                                ),
                                1L
                        )
                );

        when(proService.getProductBySku("00010001"))
                .thenReturn(
                        new ProductSnapshot(
                                "00010001",
                                "pro 2",
                                "test desc",
                                19.99,
                                Map.of(
                                        "category", "cat"
                                ),
                                1L
                        )
                );
    }

    @Test
    void createOrder_success_confirmed() {
        mockProducts();

        when(resService.reserve(any(ReservationRequest.class)))
                .thenReturn(ReservationResponse.success());
        when(orderRepo.save(any(Order.class)))
                .thenAnswer(i -> i.getArgument(0));

        Order order = orderService.createOrder(validRequest);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getItems()).hasSize(2);
        assertThat(order.getTotal()).isEqualByComparingTo(9.99 * 5 + 19.99 * 4);
    }

    @Test
    void createOrder_failure_exception() {
        mockProducts();

        when(resService.reserve(any()))
                .thenReturn(ReservationResponse.failure("Out of stock"));

        assertThatThrownBy(() ->
                orderService.createOrder(validRequest)
        )
                .isInstanceOf(ReservationFailedException.class)
                .hasMessageContaining("Out of stock");

        verify(orderRepo, never()).save(any());
        verify(eventProducer, never()).publish(any());
    }

    @Test
    void createOrder_failure_pendingRetry() {
        mockProducts();

        when(resService.reserve(any()))
                .thenReturn(ReservationResponse.error("Inventory service unavailable"));
        when(orderRepo.save(any(Order.class)))
                .thenAnswer(i -> i.getArgument(0));

        Order order = orderService.createOrder(validRequest);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING_RETRY);
        verify(eventProducer, never()).publish(any());
    }

    @Test
    void createOrder_failure_badRequest() {
        OrderRequest badRequest = new OrderRequest(List.of());

        assertThatThrownBy(() ->
                orderService.createOrder(badRequest)
        )
                .isInstanceOf(ValidationException.class);

        verifyNoInteractions(proService, resService);
    }

    @Test
    void createOrder_success_correctPrices() {
        mockProducts();

        when(resService.reserve(any()))
                .thenReturn(ReservationResponse.success());
        when(orderRepo.save(any(Order.class)))
                .thenAnswer(i -> i.getArgument(0));

        Order order = orderService.createOrder(validRequest);
        List<OrderItem> items = order.getItems();

        assertThat(items)
                .extracting(OrderItem::getPrice)
                .containsExactly(
                        9.99,
                        19.99
                );
    }
}
