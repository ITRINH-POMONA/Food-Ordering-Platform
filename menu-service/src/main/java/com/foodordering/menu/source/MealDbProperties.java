package com.foodordering.menu.source;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** NFR-11: the base URL and API key come from configuration / environment variables. */
@ConfigurationProperties(prefix = "mealdb")
public record MealDbProperties(String baseUrl, String apiKey, Duration timeout) {

    public MealDbProperties {
        if (timeout == null) {
            timeout = Duration.ofSeconds(5);
        }
    }

    public String urlWithKey() {
        return baseUrl.replaceAll("/+$", "") + "/" + apiKey;
    }
}
