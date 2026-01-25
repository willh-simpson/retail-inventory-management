package com.retail.inventory.inventory_service.service.unit;

import com.retail.inventory.inventory_service.api.dto.inventory.request.InventoryRequest;
import com.retail.inventory.inventory_service.api.dto.order.request.CommitRequest;
import com.retail.inventory.inventory_service.api.dto.order.request.ReservationRequest;
import com.retail.inventory.inventory_service.api.dto.order.response.CommitResponse;
import com.retail.inventory.inventory_service.api.dto.order.response.ReservationResponse;
import com.retail.inventory.inventory_service.application.exception.ItemNotFoundException;
import com.retail.inventory.inventory_service.application.exception.ValidationException;
import com.retail.inventory.inventory_service.application.service.InventoryService;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.model.inventory.InventoryItem;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;
import com.retail.inventory.inventory_service.domain.model.order.ReservedInventory;
import com.retail.inventory.inventory_service.domain.repository.inventory.InventoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.ProductRepository;
import com.retail.inventory.inventory_service.domain.repository.order.ReservedInventoryRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.InventoryAvailabilityUpdatedEventProducer;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.InventoryEventProducer;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.order.InventoryReservationEventProducer;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.order.StockCommittedEventProducer;
import com.retail.inventory.inventory_service.infrastructure.model.order.StockCommittedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {
    @Mock
    private InventoryRepository invRepo;
    @Mock
    private ProductRepository proRepo;
    @Mock
    private ReservedInventoryRepository reserveRepo;
    @Mock
    private InventoryEventProducer invEventProducer;
    @Mock
    private InventoryReservationEventProducer reserveEventProducer;
    @Mock
    private StockCommittedEventProducer commitEventProducer;
    @Mock
    private InventoryAvailabilityUpdatedEventProducer availabilityEventProducer;

    @InjectMocks
    private InventoryService service;

    private Product product() {
        return new Product(
                1L,
                "00589837",
                "pro",
                "pro desc",
                9.99,
                new Category(
                        1L,
                        "cat",
                        "cat desc"
                )
        );
    }

    @Test
    void addInventoryItem_success() {
        Product product = product();
        InventoryItem item = new InventoryItem(
                1L,
                product,
                5,
                "aisle 1",
                Instant.now()
        );

        when(proRepo.findById(1L))
                .thenReturn(Optional.of(product));
        when(invRepo.save(any()))
                .thenReturn(item);
        when(invRepo.findByProductSku(item.getProduct().getSku()))
                .thenReturn(Optional.of(item));

        InventoryItem result = service.addInventoryItem(
                new InventoryRequest(
                        null,
                        1L,
                        5,
                        "aisle 1",
                        item.getLastUpdated()
                )
        );

        assertThat(result.getQuantity()).isEqualTo(5);
        verify(invEventProducer).publish(any(), any());
    }

    @Test
    void reserveStock_success() {
        InventoryItem item = new InventoryItem(
                1L,
                product(),
                5,
                "aisle 1",
                Instant.now()
        );

        when(invRepo.findByProductSku("00589837"))
                .thenReturn(Optional.of(item));

        ReservationRequest req = new ReservationRequest(
                99L,
                List.of(
                        new ReservationRequest.ReservationLineItem(
                                "00589837",
                                5
                        )
                )
        );
        ReservationResponse res = service.reserveStock(req);

        assertThat(res.success()).isTrue();
        verify(reserveRepo).saveAll(any());
        verify(reserveEventProducer).publish(any());
        verify(availabilityEventProducer).publish(any());
    }

    @Test
    void reserveStock_failure_insufficientStock() {
        InventoryItem item = new InventoryItem(
                1L,
                product(),
                5,
                "aisle 1",
                Instant.now()
        );

        when(invRepo.findByProductSku("00589837"))
                .thenReturn(Optional.of(item));

        ReservationRequest req = new ReservationRequest(
                99L,
                List.of(
                        new ReservationRequest.ReservationLineItem(
                                "00589837",
                                6
                        )
                )
        );
        ReservationResponse res = service.reserveStock(req);
        System.out.println(res.badItems());

        assertThat(res.success()).isFalse();
        assertThat(res.badItems().size()).isEqualTo(1);
    }

    @Test
    void reserveStock_failure_emptyRequest_throws() {
        assertThatThrownBy(() ->
                service.reserveStock(
                        new ReservationRequest(
                                99L,
                                List.of()
                        )
                )
        )
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void commitStock_success() {
        ReservedInventory reservation = new ReservedInventory(
                99L,
                "00589837",
                4
        );
        InventoryItem item = new InventoryItem(
                1L,
                product(),
                5,
                "aisle 1",
                null
        );

        when(reserveRepo.findByOrderId(99L))
                .thenReturn(List.of(reservation));
        when(invRepo.findByProductSku("00589837"))
                .thenReturn(Optional.of(item));

        CommitResponse res = service.commitStock(
                new CommitRequest(
                        99L,
                        List.of(
                                new CommitRequest.CommitLineItem(
                                        "00589837",
                                        4
                                )
                        )
                )
        );

        assertThat(res.successful()).isTrue();
        verify(invRepo).save(any());
        verify(reserveRepo).save(any());
        verify(commitEventProducer).publish(any(StockCommittedEvent.class));
        verify(availabilityEventProducer).publish(any());
    }

    @Test
    void commitStock_failure_missingReservation_throws() {
        assertThatThrownBy(() ->
                service.commitStock(
                        new CommitRequest(
                                101L,
                                List.of(
                                        new CommitRequest.CommitLineItem(
                                                "00589837",
                                                4
                                        )
                                )
                        )
                )
        )
                .isInstanceOf(ItemNotFoundException.class);
    }
}
