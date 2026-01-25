package com.retail.inventory.catalog_service.api.controller;

import com.retail.inventory.catalog_service.api.dto.request.CatalogItemRequest;
import com.retail.inventory.catalog_service.api.dto.response.CatalogItemResponse;
import com.retail.inventory.catalog_service.application.service.CatalogService;
import com.retail.inventory.catalog_service.domain.model.catalog.CatalogItem;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/catalog")
public class CatalogController {
    private final CatalogService service;

    @GetMapping("/search")
    public ResponseEntity<List<CatalogItemResponse>> searchCatalog(
            @RequestParam(required = false) String categoryId,
            @RequestParam(defaultValue = "false") boolean includeSubcategories,
            @RequestParam(required = false) boolean activeOnly,
            @RequestParam(defaultValue = "false") boolean availableOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "asc") String sortDirection
    ) {
        List<CatalogItem> items = service.searchCatalog(
                categoryId,
                includeSubcategories,
                activeOnly,
                availableOnly,
                page,
                size,
                sort,
                sortDirection
        );

        return ResponseEntity.ok(CatalogItemResponse.fromEntityList(items));
    }

    @GetMapping("/{product_sku}")
    public ResponseEntity<CatalogItemResponse> getCatalogItem(@PathVariable("product_sku") String productSku) {
        CatalogItem item = service.getCatalogItem(productSku);

        return ResponseEntity.ok(CatalogItemResponse.fromEntity(item));
    }

    @PostMapping
    public ResponseEntity<CatalogItemResponse> addCatalogItem(@RequestBody CatalogItemRequest req) {
        CatalogItem item = service.addCatalogItem(req);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(CatalogItemResponse.fromEntity(item));
    }
}
