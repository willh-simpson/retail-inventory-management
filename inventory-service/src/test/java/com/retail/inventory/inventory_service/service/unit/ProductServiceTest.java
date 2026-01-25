package com.retail.inventory.inventory_service.service.unit;

import com.retail.inventory.inventory_service.api.dto.inventory.request.ProductRequest;
import com.retail.inventory.inventory_service.application.exception.ItemNotFoundException;
import com.retail.inventory.inventory_service.application.exception.ValidationException;
import com.retail.inventory.inventory_service.application.service.ProductService;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;
import com.retail.inventory.inventory_service.domain.repository.inventory.CategoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.ProductRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.ProductEventProducer;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    @Mock
    private ProductRepository proRepo;
    @Mock
    private CategoryRepository catRepo;
    @Mock
    private ProductEventProducer eventProducer;

    @Mock
    private MeterRegistry meterRegistry;
    @Mock
    private Counter mockCounter;
    @Mock
    private Timer mockTimer;

    @InjectMocks
    private ProductService service;

    private Category category() {
        return new Category(
                1L,
                "cat",
                "test desc"
        );
    }

    @Test
    void addProduct_success() {
        Category cat = category();
        Product pro = new Product(
                1L,
                "00589837",
                "pro",
                "test desc",
                9.99,
                cat
        );

        when(catRepo.findById(1L))
                .thenReturn(Optional.of(cat));
        when(proRepo.existsBySku("00589837"))
                .thenReturn(false);
        when(proRepo.save(any()))
                .thenReturn(pro);
        when(meterRegistry.counter(anyString(), any(String[].class)))
                .thenReturn(mock(Counter.class));

        Product result = service.addProduct(
                new ProductRequest(
                        null,
                        "00589837",
                        "pro",
                        "test desc",
                        9.99,
                        1L
                )
        );

        assertThat(result.getSku()).isEqualTo("00589837");
        verify(eventProducer).publish(any(), any());
    }

    @Test
    void addProduct_failure_invalidPrice() {
        assertThatThrownBy(() ->
                service.addProduct(
                        new ProductRequest(
                                null,
                                "00589837",
                                "pro",
                                "test desc",
                                0,
                                1L
                        )
                )
        )
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void getProduct_failure_notFound() {
        when(proRepo.findBySku("00589837"))
                .thenReturn(Optional.empty());
        when(meterRegistry.counter(anyString(), any(String[].class)))
                .thenReturn(mock(Counter.class));
        when(meterRegistry.timer(anyString()))
                .thenReturn(mock(Timer.class));

        assertThatThrownBy(() ->
                service.getProduct("00589837")
        )
                .isInstanceOf(ItemNotFoundException.class);
    }

    @Test
    void updatePrice_success() {
        Product pro = new Product(
                1L,
                "00589837",
                "pro",
                "test desc",
                9.99,
                category()
        );

        when(proRepo.findById(1L))
                .thenReturn(Optional.of(pro));
        when(proRepo.save(any()))
                .thenAnswer(i -> i.getArgument(0));
        when(meterRegistry.counter(anyString(), any(String[].class)))
                .thenReturn(mock(Counter.class));

        Product updated = service.updatePrice(1L, 4.99);

        assertThat(updated.getPrice()).isEqualTo(4.99);
    }
}
