package com.foodordering.order.menu;

import com.foodordering.contracts.rest.MenuItemDto;

import java.util.Optional;

/** Read-only access to the Menu Service (FR-24). */
public interface MenuClient {

    /** @return the item, or empty if the Menu Service says it does not exist */
    Optional<MenuItemDto> getItem(String menuItemId);
}
