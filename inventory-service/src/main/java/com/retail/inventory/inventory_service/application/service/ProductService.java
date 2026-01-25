package com.retail.inventory.inventory_service.application.service;

import com.retail.inventory.common.messaging.model.EventType;
import com.retail.inventory.inventory_service.api.dto.inventory.request.ProductRequest;
import com.retail.inventory.inventory_service.application.exception.ItemNotFoundException;
import com.retail.inventory.inventory_service.application.exception.ItemProcessingException;
import com.retail.inventory.inventory_service.application.exception.ValidationException;
import com.retail.inventory.inventory_service.infrastructure.model.inventory.ProductSnapshot;
import com.retail.inventory.inventory_service.domain.model.inventory.Category;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;
import com.retail.inventory.inventory_service.domain.repository.inventory.CategoryRepository;
import com.retail.inventory.inventory_service.domain.repository.inventory.ProductRepository;
import com.retail.inventory.inventory_service.infrastructure.messaging.producer.inventory.ProductEventProducer;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * implement application to server connection with "products" table in postgres db
 */
@Service
public class ProductService {
    private final ProductRepository productRepo;
    private final CategoryRepository categoryRepo;

    private final ProductEventProducer eventProducer;
    private final MeterRegistry meterRegistry;

    public ProductService(ProductRepository productRepo, CategoryRepository categoryRepo, ProductEventProducer eventProducer, MeterRegistry meterRegistry) {
        this.productRepo = productRepo;
        this.categoryRepo = categoryRepo;
        this.eventProducer = eventProducer;
        this.meterRegistry = meterRegistry;
    }

    private Product fromRequestDto(ProductRequest req) {
        Category category = categoryRepo
                .findById(req.categoryId())
                .orElseThrow(() -> {
                    meterRegistry.counter("products.errors", "type", "category_not_found").increment();
                    return new ItemNotFoundException(
                            ItemNotFoundException.ITEM_CATEGORY,
                            ItemNotFoundException.TYPE_ID,
                            req.categoryId().toString()
                    );
                });

        return new Product(req.id(), req.sku(), req.name(), req.description(), req.price(), category);
    }

    /**
     * return a specific product via SKU in "products" table
     *
     * @param sku product SKU number
     * @return matching product or throw error if not found
     */
    public Product getProduct(String sku) {
        long start = System.currentTimeMillis();

        try {
            Product product = productRepo
                    .findBySku(sku)
                    .orElseThrow(() -> {
                        meterRegistry.counter("products.errors", "type", "not_found").increment();
                        return new ItemNotFoundException(
                                ItemNotFoundException.ITEM_PRODUCT,
                                ItemNotFoundException.TYPE_SKU,
                                sku
                        );
                    });

            meterRegistry.counter("products.found").increment();

            return product;
        } catch (Exception e) {
            meterRegistry.counter("products.errors", "type", "system_error").increment();
            throw e;
        } finally {
            long duration = System.currentTimeMillis() - start;
            meterRegistry.timer("products.lookup.time").record(duration, TimeUnit.MILLISECONDS);
        }
    }

    /**
     * return all products in "products" table
     *
     * @return list of all mapped products
     */
    public List<Product> getAllProducts() {
        return productRepo.findAll();
    }

    /**
     * add product to "products" table
     *
     * @param req product to add
     * @return product upon successful
     */
    public Product addProduct(ProductRequest req) {
        if (req.sku() == null || req.sku().isBlank()) {
            throw new ValidationException(
                    ValidationException.PRODUCT_SKU,
                    ValidationException.EMPTY_STRING
            );
        }

        if (req.price() <= 0) {
            throw new ValidationException(
                    ValidationException.PRODUCT_PRICE,
                    ValidationException.ZERO_OR_LESS
            );
        }

        if (productRepo.existsBySku(req.sku())) {
            throw new ItemProcessingException(
                    ItemProcessingException.ITEM_PRODUCT,
                    ItemProcessingException.ALREADY_EXISTS,
                    req.sku()
            );
        }

        Product product = fromRequestDto(req);
        Product saved = productRepo.save(product);

        // increment counter when a new product is added
        meterRegistry.counter("products.added").increment();

        ProductSnapshot snapshot = ProductSnapshot.fromEntity(saved);
        eventProducer.publish(snapshot, EventType.PRODUCT_CREATED);

        return saved;
    }

    /**
     * change a product's price
     *
     * @param id product id
     * @param price new price
     * @return product upon successful
     */
    public Product updatePrice(Long id, double price) {
        if (price <= 0) {
            throw new ValidationException(
                    ValidationException.PRODUCT_PRICE,
                    ValidationException.ZERO_OR_LESS
            );
        }

        Product product = productRepo
                .findById(id)
                .orElseThrow(() -> {
                    meterRegistry.counter("products.errors", "type", "not_found").increment();
                    return new ItemNotFoundException(
                            ItemNotFoundException.ITEM_PRODUCT,
                            ItemNotFoundException.TYPE_ID,
                            id.toString()
                    );
                });

        if (product.getPrice() == price) {
            throw new ItemProcessingException(
                    ItemProcessingException.ITEM_PRODUCT,
                    ItemProcessingException.PRICE_SAME,
                    String.valueOf(price)
            );
        }

        product.setPrice(price);
        meterRegistry.counter("products.price_updates").increment();

        return productRepo.save(product);
    }

    // integration with order_service
    @Cacheable(value = "product-snapshot", key = "#sku")
    public ProductSnapshot getProductBySku(String sku) {
        return productRepo.findBySku(sku)
                .map(p -> {
                    meterRegistry.counter("products.snapshot_requests").increment();
                    return ProductSnapshot.fromEntity(p);
                })
                .orElseThrow(() -> {
                    meterRegistry.counter("products.errors", "type", "snapshot_not_found").increment();
                    return new ItemNotFoundException(
                            ItemNotFoundException.ITEM_PRODUCT,
                            ItemNotFoundException.TYPE_SKU,
                            sku
                    );
                });
    }
}
