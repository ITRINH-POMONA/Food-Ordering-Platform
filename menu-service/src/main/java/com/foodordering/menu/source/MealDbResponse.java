package com.foodordering.menu.source;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** TheMealDB wraps results in {"meals": [...]}, and returns {"meals": null} when nothing matches. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MealDbResponse(List<MealDbMeal> meals) {
}
