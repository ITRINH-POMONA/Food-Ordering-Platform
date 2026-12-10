package com.foodordering.menu.source;

import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.function.Supplier;

/** Adaptee: a thin HTTP client for TheMealDB's public API. */
public class MealDbClient {

    private final RestClient restClient;

    /**
     * @param restClient a client whose base URL already ends with the API key,
     *                   e.g. https://www.themealdb.com/api/json/v1/1
     */
    public MealDbClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public List<MealDbMeal> searchByName(String query) {
        return call(() -> restClient.get()
                .uri(b -> b.path("/search.php").queryParam("s", query).build())
                .retrieve()
                .body(MealDbResponse.class));
    }

    /** filter.php returns only id, name and picture for each meal. */
    public List<MealDbMeal> filterByCategory(String category) {
        return call(() -> restClient.get()
                .uri(b -> b.path("/filter.php").queryParam("c", category).build())
                .retrieve()
                .body(MealDbResponse.class));
    }

    private List<MealDbMeal> call(Supplier<MealDbResponse> request) {
        try {
            MealDbResponse response = request.get();
            if (response == null || response.meals() == null) {
                return List.of();
            }
            return response.meals();
        } catch (RestClientException e) {
            throw new MealDbUnavailableException("TheMealDB is unavailable: " + e.getMessage(), e);
        }
    }
}
