package com.retail.inventory.inventory_service.api.controller.advice;

import com.retail.inventory.inventory_service.api.controller.InventoryController;
import com.retail.inventory.inventory_service.application.exception.ItemNotFoundException;
import com.retail.inventory.inventory_service.application.exception.ItemProcessingException;
import com.retail.inventory.inventory_service.application.exception.ValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

@RestControllerAdvice(assignableTypes = InventoryController.class)
public class InventoryExceptionHandler {

    private Map<String, Object> error(String type, String msg) {
        return Map.of(
                "error", type,
                "message", msg,
                "timestamp", Instant.now()
        );
    }

    @ExceptionHandler(ItemNotFoundException.class)
    public ResponseEntity<?> handleNotFound(ItemNotFoundException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(error("not_found", ex.getMessage()));
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<?> handleValidationFailed(ValidationException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(error("validation_error", ex.getMessage()));
    }

    @ExceptionHandler(ItemProcessingException.class)
    ResponseEntity<?> handleProcessingFailed(ItemProcessingException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error("item_processing_error", ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGeneric(Exception ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(error("internal_error", Objects.requireNonNullElse(ex.getMessage(), "Unexpected error")));
    }
}
