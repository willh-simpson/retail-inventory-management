package com.retail.inventory.inventory_service.application.exception;

public class ValidationException extends RuntimeException {
    public static String CATEGORY_NAME = "Category name";
    public static String PRODUCT_SKU = "Product SKU";
    public static String PRODUCT_PRICE = "Product price";
    public static String INVENTORY_RESERVATION = "Reservation";
    public static String INVENTORY_RESERVATION_ITEM = "Reservation item";

    public static String EMPTY_STRING = "must not be empty";
    public static String EMPTY_LIST = "must contain at least 1 item";
    public static String EMPTY_QUANTITY = "must have quantity greater than 0";
    public static String ZERO_OR_LESS = "must be greater than 0";
    public static String DUPLICATE_ITEM = "already contains item";

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(
            String item,
            String errorType
    ) {
        super(
                item + " "
                + errorType
        );
    }

    public ValidationException(
            String item,
            String errorType,
            String identifier
    ) {
        super(
                item + " "
                + errorType + " -> "
                + identifier
        );
    }
}
