package com.retail.inventory.inventory_service.service.unit;

import com.retail.inventory.inventory_service.api.dto.inventory.request.CategoryRequest;
import com.retail.inventory.inventory_service.application.exception.ItemNotFoundException;
import com.retail.inventory.inventory_service.application.exception.ItemProcessingException;
import com.retail.inventory.inventory_service.application.exception.ValidationException;
import com.retail.inventory.inventory_service.application.service.CategoryService;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.repository.inventory.CategoryRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.CategoryEventProducer;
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
public class CategoryServiceTest {
    @Mock
    private CategoryRepository repo;
    @Mock
    private CategoryEventProducer eventProducer;

    @InjectMocks
    private CategoryService service;

    @Test
    void addCategory_success() {
        Category cat = new Category(
                null,
                "test",
                "test desc"
        );

        when(repo.existsByName("test"))
                .thenReturn(false);
        when(repo.save(any(Category.class)))
                .thenReturn(cat);

        Category result = service.addCategory(
                new CategoryRequest(null, "test", "test desc")
        );

        assertThat(result.getName()).isEqualTo("test");
        verify(repo).save(any(Category.class));
        verify(eventProducer).publish(any(), any());
    }

    @Test
    void addCategory_failure_emptyName() {
        assertThatThrownBy(() ->
                service.addCategory(
                        new CategoryRequest(
                                null,
                                "",
                                "desc"
                        )
                )
        )
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("empty");

        verifyNoInteractions(repo, eventProducer);
    }

    @Test
    void addCategory_failure_duplicateName() {
        when(repo.existsByName("test")).thenReturn(true);

        assertThatThrownBy(() ->
                service.addCategory(
                        new CategoryRequest(
                                null,
                                "test",
                                "test desc"
                        )
                )
        )
                .isInstanceOf(ItemProcessingException.class);

        verify(repo, never()).save(any());
    }

    @Test
    void getCategory_success() {
        Category cat = new Category(
                null,
                "test",
                "test desc"
        );

        when(repo.findByName("test")).thenReturn(Optional.of(cat));

        Category result = service.getCategory("test");

        assertThat(result).isEqualTo(cat);
    }

    @Test
    void getCategory_failure_notFound() {
        when(repo.findByName("test"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.getCategory("test")
        )
                .isInstanceOf(ItemNotFoundException.class);
    }

    @Test
    void changeName_success() {
        Category cat = new Category(
                1L,
                "test",
                "test desc"
        );

        when(repo.existsByName("new"))
                .thenReturn(false);
        when(repo.findById(1L))
                .thenReturn(Optional.of(cat));
        when(repo.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        Category newCat = service.changeName(1L, "new");

        assertThat(newCat.getName()).isEqualTo("new");
        verify(repo).save(cat);
    }

    @Test
    void changeName_failure_duplicateName() {
        when(repo.existsByName("new"))
                .thenReturn(true);

        assertThatThrownBy(() ->
                service.changeName(1L, "new")
        )
                .isInstanceOf(ItemProcessingException.class);
    }
}
