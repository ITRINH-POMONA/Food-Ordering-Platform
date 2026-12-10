package com.foodordering.menu.api;

import com.foodordering.menu.domain.MenuItemNotFoundException;
import com.foodordering.menu.source.MealDbUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MenuItemNotFoundException.class)
    public ResponseEntity<ErrorResponse> notFound(MenuItemNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(e.getMessage()));
    }

    /** FR-5: a clear error for an import that can not be completed. */
    @ExceptionHandler(MealDbUnavailableException.class)
    public ResponseEntity<ErrorResponse> mealDbDown(MealDbUnavailableException e) {
        log.warn("Import failed: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponse("External menu source is unavailable; the stored menu is unchanged"));
    }
}
