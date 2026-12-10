package com.foodordering.order.validation;

public class InvalidOrderException extends RuntimeException {

    public InvalidOrderException(String reason) {
        super(reason);
    }
}
