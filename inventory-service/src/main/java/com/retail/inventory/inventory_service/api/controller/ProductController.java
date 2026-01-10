package com.retail.inventory.inventory_service.api.controller;

import com.retail.inventory.inventory_service.api.dto.inventory.response.ProductResponse;
import com.retail.inventory.inventory_service.api.dto.inventory.request.ProductPriceRequest;
import com.retail.inventory.inventory_service.api.dto.inventory.request.ProductRequest;
import com.retail.inventory.inventory_service.application.service.ProductService;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * implement application to server connection with "products" table in postgres db
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> addProduct(@RequestBody ProductRequest req) {
        Product product = service.addProduct(req);

        // POST request needs to return HTTP 201 status if product was successfully created
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ProductResponse.fromEntity(product));
    }

    @GetMapping("/{sku}")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable String sku) {
        Product product = service.getProduct(sku);

        // ok() returns HTTP status 200
        return ResponseEntity.ok(ProductResponse.fromEntity(product));
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        List<Product> products = service.getAllProducts();

        return ResponseEntity.ok(ProductResponse.fromEntityList(products));
    }

    @PutMapping("/{id}/price")
    public ResponseEntity<ProductResponse> updatePrice(@PathVariable Long id, @RequestBody ProductPriceRequest req) {
        Product product = service.updatePrice(id, req.price());

        return ResponseEntity.ok(ProductResponse.fromEntity(product));
    }
}
