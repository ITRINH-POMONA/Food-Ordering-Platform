package com.foodordering.menu.source;

import com.foodordering.menu.domain.MenuItem;

import java.util.List;
import java.util.Objects;

/**
 * Adapter (FR-2): the only class that knows TheMealDB field names. It turns
 * {@link MealDbMeal} into the application's {@link MenuItem}.
 */
public class MealDbAdapter implements MenuSource {

    private final MealDbClient client;

    public MealDbAdapter(MealDbClient client) {
        this.client = client;
    }

    @Override
    public List<MenuItem> search(String query) {
        return client.searchByName(query).stream()
                .map(meal -> toMenuItem(meal, null))
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public List<MenuItem> byCategory(String category) {
        return client.filterByCategory(category).stream()
                .map(meal -> toMenuItem(meal, category))
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * Maps one meal. A meal without an id or name cannot become a menu item and is skipped.
     * Missing optional fields stay null.
     */
    MenuItem toMenuItem(MealDbMeal meal, String knownCategory) {
        if (meal == null || isBlank(meal.idMeal()) || isBlank(meal.strMeal())) {
            return null;
        }
        String category = isBlank(meal.strCategory()) ? knownCategory : meal.strCategory();
        return new MenuItem(meal.idMeal(), meal.strMeal().trim(), category, meal.strArea(), meal.strMealThumb());
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
