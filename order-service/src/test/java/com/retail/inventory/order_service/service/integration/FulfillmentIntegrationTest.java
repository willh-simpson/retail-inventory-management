package com.retail.inventory.order_service.service.integration;

import com.retail.inventory.order_service.api.controller.OrderController;
import com.retail.inventory.order_service.api.dto.fulfillment.response.FulfillmentResult;
import com.retail.inventory.order_service.application.service.fulfillment.FulfillmentProcessor;
import com.retail.inventory.order_service.application.service.fulfillment.FulfillmentService;
import com.retail.inventory.order_service.application.service.order.OrderService;
import com.retail.inventory.order_service.domain.model.document.fulfillment.FulfillmentSnapshot;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.OrderItem;
import com.retail.inventory.order_service.domain.model.order.OrderStatus;
import com.retail.inventory.order_service.domain.repository.event.OutboxEventRepository;
import com.retail.inventory.order_service.domain.repository.order.OrderRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.fulfillment.FulfillmentSnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.CategorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.InventorySnapshotRepository;
import com.retail.inventory.order_service.domain.repository.snapshot.inventory.ProductSnapshotRepository;
import com.retail.inventory.order_service.infrastructure.messaging.consumer.order.OrderCreatedEventConsumer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.fulfillment.OrderFulfilledEventProducer;
import com.retail.inventory.order_service.infrastructure.messaging.producer.order.OrderCreatedEventProducer;
import com.retail.inventory.order_service.infrastructure.model.fulfillment.OrderFulfilledEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(
        properties = {
                "inventory.service.url=http://localhost:8081/api/inventory"
        }
)
@ActiveProfiles("test")
public class FulfillmentIntegrationTest {
    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private FulfillmentService fulfillmentService;
    @Autowired
    private OrderRepository orderRepo;
    @Autowired
    private OutboxEventRepository outboxRepo;

    @MockBean
    private FulfillmentSnapshotRepository snapshotRepo;
    @MockBean
    private FulfillmentProcessor processor;
    @MockBean
    private OrderFulfilledEventProducer eventProducer;

    // if all mongo repositories aren't mocked then other tests will try to spin up real mongo and then crash
    @MockBean
    private CategorySnapshotRepository categorySnapshotRepo;
    @MockBean
    private InventorySnapshotRepository inventorySnapshotRepo;
    @MockBean
    private ProductSnapshotRepository productSnapshotRepo;

    /*
     * required mocks for spring boot to start up
     */
    @MockBean
    private OrderController orderController;
    @MockBean
    private OrderService orderService;

    private Order confirmedOrder;

    @BeforeEach
    void setup() {
        jdbc.execute("TRUNCATE TABLE orders RESTART IDENTITY CASCADE");

        confirmedOrder = new Order(
                OrderStatus.CONFIRMED,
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
        confirmedOrder.getItems()
                .forEach(i -> i.setOrder(confirmedOrder));

        confirmedOrder = orderRepo.save(confirmedOrder);
    }

    @Test
    void startFulfillment_success() {
        when(processor.process(any()))
                .thenReturn(
                        FulfillmentResult.success(
                                List.of(
                                        new FulfillmentSnapshot.FulfillmentItemSnapshot(
                                                "00589837",
                                                5,
                                                9.99,
                                                9.99 * 5
                                        ),
                                        new FulfillmentSnapshot.FulfillmentItemSnapshot(
                                                "00010001",
                                                4,
                                                19.99,
                                                19.99 * 4
                                        )
                                ),
                                Map.of(
                                        "fulfilled_timestamp", Instant.now(),
                                        "fulfillment_batch_id", UUID.randomUUID().toString(),
                                        "processor_id", "TEST",
                                        "processing_time_ms", 10L,
                                        "automation_mode", "auto"
                                )
                        )
                );
        when(snapshotRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        fulfillmentService.startFulfillment(confirmedOrder.getId().toString());

        Order updated = orderRepo.findById(confirmedOrder.getId())
                .orElseThrow();

        assertThat(updated.getStatus()).isEqualTo(OrderStatus.FULFILLMENT_PROCESSED);
        assertThat(outboxRepo.findAll()).isNotEmpty();
        verify(snapshotRepo, times(2)).save(any(FulfillmentSnapshot.class));
        verify(eventProducer).publish(any(OrderFulfilledEvent.class));
    }

    @Test
    void startFulfillment_failure_processorFailure() {
        when(processor.process(any()))
                .thenReturn(FulfillmentResult.failure(FulfillmentResult.PROCESSOR_ERROR));
        when(snapshotRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        fulfillmentService.startFulfillment(confirmedOrder.getId().toString());

        Order updated = orderRepo.findById(confirmedOrder.getId())
                .orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(OrderStatus.FULFILLMENT_FAILED);
    }

    @Test
    void startFulfillment_failure_throwsException() {
        confirmedOrder.setStatus(OrderStatus.PENDING_RETRY);
        orderRepo.save(confirmedOrder);

        assertThatThrownBy(() ->
                fulfillmentService.startFulfillment(confirmedOrder.getId().toString())
        )
                .isInstanceOf(RuntimeException.class);
    }
}
