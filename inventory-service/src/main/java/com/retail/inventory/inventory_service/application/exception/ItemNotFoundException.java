package com.retail.inventory.inventory_service.application.exception;

public class ItemNotFoundException extends RuntimeException {
    public static final String ITEM_CATEGORY = "category";
    public static final String ITEM_INVENTORY = "inventory";
    public static final String ITEM_PRODUCT = "product";
    public static final String ITEM_RESERVATION = "reservation";

    public static final String TYPE_ID = "id";
    public static final String TYPE_ORDER_ID = "order_id";
    public static final String TYPE_NAME = "name";
    public static final String TYPE_SKU = "sku";

    public ItemNotFoundException(String message) {
        super(message);
    }

    public ItemNotFoundException(String item, String itemType, String identifier) {
        super(item + "_" + itemType + ":" + identifier);
    }
}
