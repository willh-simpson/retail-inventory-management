package com.retail.inventory.order_service.api.controller.advice;

import com.retail.inventory.common.messaging.InventoryReservationStatus;
import com.retail.inventory.order_service.api.controller.OrderController;
import com.retail.inventory.order_service.domain.exception.ReservationFailedException;
import com.retail.inventory.order_service.domain.exception.ValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.Objects;

@RestControllerAdvice(assignableTypes = OrderController.class)
public class OrderExceptionHandler {

    @ExceptionHandler(ReservationFailedException.class)
    public ResponseEntity<?> handleReservationFailed(ReservationFailedException ex) {
        String message = ex.getMessage();
        InventoryReservationStatus status = InventoryReservationStatus.ERROR;

        if (message.toLowerCase().contains("failure")) {
            status = InventoryReservationStatus.FAILURE;
        }

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of(
                        "error", "reservation_failed",
                        "status", status,
                        "message", message
                ));
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<?> handleValidationFailed(ValidationException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(Map.of(
                        "error", "validation_failed",
                        "message", ex.getMessage()
                ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGeneric(Exception ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "error", "internal_error",
                        "message", Objects.requireNonNullElse(ex.getMessage(), "Unexpected error")
                ));
    }
}
