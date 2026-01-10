package com.retail.inventory.order_service.domain.exception.fulfillment;

public class FulfillmentProcessingException extends RuntimeException {
    public static final String ORDER_NOT_CONFIRMED = "Order is not confirmed";
    public static final String RECORD_TRANSITION_FAILED = "Failed to record transition + enqueue outbox event";
    public static final String FULFILLMENT_FAILED = "Fulfillment failed for order: ";

    public FulfillmentProcessingException(String message) {
        super(message);
    }

    public FulfillmentProcessingException(String message, Throwable cause) {
        super(message, cause);
    }

    public FulfillmentProcessingException(String message, String orderId, Throwable cause) {
        super(message + orderId, cause);
    }
}
