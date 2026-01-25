package com.retail.inventory.inventory_service.application.service;

import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.api.dto.inventory.request.CategoryRequest;
import com.retail.inventory.inventory_service.application.exception.ItemNotFoundException;
import com.retail.inventory.inventory_service.application.exception.ItemProcessingException;
import com.retail.inventory.inventory_service.application.exception.ValidationException;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.CategorySnapshot;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.repository.inventory.CategoryRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.CategoryEventProducer;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * directly connect with repo and server connection for "categories" table
 */
@Service
public class CategoryService {
    private final CategoryRepository repo;

    private final CategoryEventProducer eventProducer;

    public CategoryService(CategoryRepository repo, CategoryEventProducer eventProducer) {
        this.repo = repo;
        this.eventProducer = eventProducer;
    }

    private Category fromRequestDto(CategoryRequest req) {
        return new Category(req.id(), req.name(), req.description());
    }

    private Category publishCategoryEvent(Category category, EventType eventType) {
        eventProducer.publish(CategorySnapshot.fromEntity(category), eventType);

        return category;
    }

    public Category getCategory(String name) {
        return repo
                .findByName(name)
                .orElseThrow(() ->
                        new ItemNotFoundException(
                            ItemNotFoundException.ITEM_CATEGORY,
                                ItemNotFoundException.TYPE_NAME,
                                name
                        )
                );
    }

    public List<Category> getAllCategories() {
        return repo.findAll();
    }

    public Category addCategory(CategoryRequest req) {
        if (req.name() == null || req.name().isBlank()) {
            throw new ValidationException(
                    ValidationException.CATEGORY_NAME,
                    ValidationException.EMPTY_STRING
            );
        }

        if (repo.existsByName(req.name())) {
            throw new ItemProcessingException(
                    ItemProcessingException.ITEM_CATEGORY,
                    ItemProcessingException.ALREADY_EXISTS,
                    req.name()
            );
        }

        Category category = fromRequestDto(req);
        Category saved = repo.save(category);

        return publishCategoryEvent(saved, EventType.CATEGORY_CREATED);
    }

    public Category changeName(Long id, String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException(
                    ValidationException.CATEGORY_NAME,
                    ValidationException.EMPTY_STRING
            );
        }

        if (repo.existsByName(name)) {
            throw new ItemProcessingException(
                    ItemProcessingException.ITEM_CATEGORY,
                    ItemProcessingException.ALREADY_EXISTS,
                    name
            );
        }

        Category category = repo
                .findById(id)
                .orElseThrow(() ->
                        new ItemNotFoundException(
                                ItemNotFoundException.ITEM_CATEGORY,
                                ItemNotFoundException.TYPE_ID,
                                id.toString()
                        )
                );

        category.setName(name);
        Category saved = repo.save(category);

        return publishCategoryEvent(saved, EventType.CATEGORY_UPDATED);
    }
}
