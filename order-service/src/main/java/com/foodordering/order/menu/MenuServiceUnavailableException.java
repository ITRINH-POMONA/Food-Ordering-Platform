package com.foodordering.order.menu;

public class MenuServiceUnavailableException extends RuntimeException {

    public MenuServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
