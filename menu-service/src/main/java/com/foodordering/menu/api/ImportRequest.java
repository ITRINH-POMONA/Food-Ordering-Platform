package com.foodordering.menu.api;

/** Import by search term ("query") or by category; one of the two is required. */
public record ImportRequest(String query, String category) {

    public boolean isValid() {
        return (query != null && !query.isBlank()) || (category != null && !category.isBlank());
    }
}
