package com.foodordering.menu.domain;

public class MenuItemNotFoundException extends RuntimeException {

    public MenuItemNotFoundException(String id) {
        super("Menu item " + id + " does not exist");
    }
}
