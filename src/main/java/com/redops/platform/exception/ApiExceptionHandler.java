package com.redops.platform.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException exception) {
        Map<String, String> fields = new java.util.LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                fields.put(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(Map.of("status", 400, "error", "VALIDATION_ERROR",
                "fields", fields, "timestamp", Instant.now().toString()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> badRequest(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("status", 400, "error", "BAD_REQUEST",
                "message", exception.getMessage(), "timestamp", Instant.now().toString()));
    }

    @ExceptionHandler(com.redops.platform.tenant.TenantRequiredException.class)
    public ResponseEntity<Map<String, Object>> tenantRequired(com.redops.platform.tenant.TenantRequiredException exception) {
        return ResponseEntity.badRequest().body(Map.of("status", 400, "error", "TENANT_REQUIRED",
                "message", exception.getMessage(), "timestamp", Instant.now().toString()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> serverError(Exception exception) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "status", 500, "error", "INTERNAL_ERROR", "timestamp", Instant.now().toString()));
    }
}
