package com.retail.inventory.order_service.service.unit.fulfillment;

import com.retail.inventory.order_service.api.dto.fulfillment.response.FulfillmentResult;
import com.retail.inventory.order_service.application.service.fulfillment.FulfillmentProcessor;
import com.retail.inventory.order_service.domain.model.order.Order;
import com.retail.inventory.order_service.domain.model.order.OrderItem;
import com.retail.inventory.order_service.domain.model.order.metadata.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
public class FulfillmentProcessorTest {
    @InjectMocks
    private FulfillmentProcessor processor;

    @Test
    void process_success() {
        Order order = new Order(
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

        FulfillmentResult result = processor.process(order);

        assertThat(result.successful()).isTrue();
        assertThat(result.items()).hasSize(2);
        assertThat(result.metadata()).containsKeys(
                "fulfilled_timestamp",
                "fulfillment_batch_id",
                "processor_id",
                "processing_time_ms",
                "automation_mode"
        );
    }

    @Test
    void process_failure_nullOrder() {
        FulfillmentResult result = processor.process(null);

        assertThat(result.successful()).isFalse();
        assertThat(result.failureReason()).isEqualTo(FulfillmentResult.ORDER_NOT_FOUND);
    }

    @Test
    void process_failure_noItems() {
        Order order = new Order(
                OrderStatus.CONFIRMED,
                new ArrayList<>(List.of())
        );

        FulfillmentResult result = processor.process(order);

        assertThat(result.successful()).isFalse();
        assertThat(result.failureReason()).isEqualTo(FulfillmentResult.NO_ITEMS);
    }

    @Test
    void process_failure_invalidQuantity() {
        Order order = new Order(
                OrderStatus.CONFIRMED,
                new ArrayList<>(
                        List.of(
                                new OrderItem(
                                        "00589837",
                                        0,
                                        9.99
                                )
                        )
                )
        );

        FulfillmentResult result = processor.process(order);

        assertThat(result.successful()).isFalse();
        assertThat(result.failureReason()).isEqualTo(FulfillmentResult.INVALID_QUANTITY);
    }

    @Test
    void process_failure_invalidPrice() {
        Order order = new Order(
                OrderStatus.CONFIRMED,
                new ArrayList<>(
                        List.of(
                                new OrderItem(
                                        "00589837",
                                        5,
                                        -1.0
                                )
                        )
                )
        );

        FulfillmentResult result = processor.process(order);

        assertThat(result.successful()).isFalse();
        assertThat(result.failureReason()).isEqualTo(FulfillmentResult.INVALID_PRICE);
    }
}
