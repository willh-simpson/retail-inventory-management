package com.retail.inventory.catalog_service.application.exception;

public class ItemNotFoundException extends RuntimeException {
    public static final String CATEGORY = "Category";
    public static final String PRODUCT_SKU = "Product SKU";

    public ItemNotFoundException(String item, String identifier) {
        super(item + " not found -> " + identifier);
    }
}
