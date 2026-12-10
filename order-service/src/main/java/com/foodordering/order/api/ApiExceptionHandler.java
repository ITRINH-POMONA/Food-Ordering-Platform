package com.foodordering.order.api;

import com.foodordering.order.domain.InvalidTransitionException;
import com.foodordering.order.domain.OrderNotFoundException;
import com.foodordering.order.menu.MenuServiceUnavailableException;
import com.foodordering.order.validation.InvalidOrderException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    /** FR-7: the reason for the first rule the order fails. */
    @ExceptionHandler(InvalidOrderException.class)
    public ResponseEntity<ErrorResponse> invalidOrder(InvalidOrderException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
    }

    /** NFR-11: malformed input is refused with a clear reason. */
    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> badInput(Exception e) {
        return ResponseEntity.badRequest().body(new ErrorResponse("Malformed request: " + e.getMessage()));
    }

    /** FR-13: a change the current state does not allow. */
    @ExceptionHandler(InvalidTransitionException.class)
    public ResponseEntity<ErrorResponse> invalidTransition(InvalidTransitionException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse(e.getMessage()));
    }

    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<ErrorResponse> notFound(OrderNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(e.getMessage()));
    }

    @ExceptionHandler(MenuServiceUnavailableException.class)
    public ResponseEntity<ErrorResponse> menuDown(MenuServiceUnavailableException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponse("Menu Service is unavailable; the order was not placed"));
    }
}
