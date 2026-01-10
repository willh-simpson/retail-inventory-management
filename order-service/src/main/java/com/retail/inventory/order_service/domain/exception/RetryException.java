package com.retail.inventory.order_service.domain.exception;

public class RetryException extends RuntimeException {
    public static final String ORIGIN_ORDER_NOT_FOUND = "Retry order references non-existent order ID";

    public RetryException(String message) {
        super(message);
    }
}
