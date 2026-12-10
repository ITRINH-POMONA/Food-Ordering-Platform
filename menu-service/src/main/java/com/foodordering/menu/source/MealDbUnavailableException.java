package com.foodordering.menu.source;

/** TheMealDB timed out, could not be reached or answered with an error (FR-5). */
public class MealDbUnavailableException extends RuntimeException {

    public MealDbUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
