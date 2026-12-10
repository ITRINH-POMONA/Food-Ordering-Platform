package com.foodordering.kitchen.api;

import com.foodordering.kitchen.domain.IllegalTicketTransitionException;
import com.foodordering.kitchen.domain.TicketNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(TicketNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(TicketNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("reason", e.getMessage()));
    }

    @ExceptionHandler(IllegalTicketTransitionException.class)
    public ResponseEntity<Map<String, String>> conflict(IllegalTicketTransitionException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("reason", e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> badInput(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(Map.of("reason", "Invalid value for " + e.getName()));
    }
}
