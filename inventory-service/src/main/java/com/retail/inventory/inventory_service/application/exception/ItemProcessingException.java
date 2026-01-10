package com.retail.inventory.inventory_service.application.exception;

public class ItemProcessingException extends RuntimeException {
    public static String ITEM_CATEGORY = "Category";
    public static String ITEM_PRODUCT = "Product";
    public static String ITEM_RESERVATION = "Reservation";

    public static String ALREADY_EXISTS = "already exists";
    public static String PRICE_SAME = "price is unchanged";
    public static String ALREADY_COMMITTED = "already committed";
    public static String ALREADY_RELEASED = "already released";

    public ItemProcessingException(String message) {
        super(message);
    }

    public ItemProcessingException(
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
