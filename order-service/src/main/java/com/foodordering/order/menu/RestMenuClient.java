package com.foodordering.order.menu;

import com.foodordering.contracts.rest.MenuItemDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Optional;

@Component
public class RestMenuClient implements MenuClient {

    private final RestClient restClient;

    public RestMenuClient(@Value("${menu-service.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(2));
        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public Optional<MenuItemDto> getItem(String menuItemId) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/api/menu/{id}", menuItemId)
                    .retrieve()
                    .body(MenuItemDto.class));
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return Optional.empty();
            }
            throw new MenuServiceUnavailableException("Menu Service answered " + e.getStatusCode(), e);
        } catch (RestClientException e) {
            throw new MenuServiceUnavailableException("Menu Service is unavailable", e);
        }
    }
}
