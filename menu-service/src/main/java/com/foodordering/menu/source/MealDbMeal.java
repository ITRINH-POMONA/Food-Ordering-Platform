package com.foodordering.menu.source;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** TheMealDB's external format. Only the adapter and client see this. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MealDbMeal(
        String idMeal,
        String strMeal,
        String strCategory,
        String strArea,
        String strMealThumb) {
}
