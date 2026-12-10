package com.foodordering.menu.source;

import com.foodordering.menu.domain.MenuItem;

import java.util.List;

/**
 * Adapter target: where menu items come from. The Menu Service only knows this
 * interface, so TheMealDB can be replaced, or faked in tests.
 */
public interface MenuSource {

    /** Meals whose name matches the search term. */
    List<MenuItem> search(String query);

    /** Meals in a category. */
    List<MenuItem> byCategory(String category);
}
