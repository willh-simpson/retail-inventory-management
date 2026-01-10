package com.retail.inventory.inventory_service.api.dto.inventory.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.retail.inventory.inventory_service.domain.model.inventory.Product;

import java.util.ArrayList;
import java.util.List;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        double price,
        @JsonProperty("category_id") Long categoryId) {
    public static ProductResponse fromEntity(Product product) {
        return new ProductResponse(product.getId(), product.getSku(), product.getName(), product.getDescription(), product.getPrice(), product.getCategory().getId());
    }

    public static List<ProductResponse> fromEntityList(List<Product> products) {
        List<ProductResponse> dtoList = new ArrayList<>();

        for (Product product : products) {
            dtoList.add(fromEntity(product));
        }

        return dtoList;
    }
}
