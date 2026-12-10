package com.foodordering.menu.source;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

/** Test helper: a local WireMock server that plays back recorded TheMealDB responses (NFR-9). */
public final class MealDbStub {

    public static final String API_KEY = "1";

    private MealDbStub() {
    }

    public static WireMockServer start() {
        WireMockServer server = new WireMockServer(wireMockConfig().dynamicPort());
        server.start();
        return server;
    }

    public static void stubSearch(WireMockServer server, String query, String recordedFile) {
        server.stubFor(get(urlPathEqualTo("/" + API_KEY + "/search.php"))
                .withQueryParam("s", equalTo(query))
                .willReturn(json(recorded(recordedFile))));
    }

    public static void stubCategory(WireMockServer server, String category, String recordedFile) {
        server.stubFor(get(urlPathEqualTo("/" + API_KEY + "/filter.php"))
                .withQueryParam("c", equalTo(category))
                .willReturn(json(recorded(recordedFile))));
    }

    public static MealDbClient client(WireMockServer server, Duration timeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        return new MealDbClient(RestClient.builder()
                .baseUrl(server.baseUrl() + "/" + API_KEY)
                .requestFactory(factory)
                .build());
    }

    public static String recorded(String file) {
        try (InputStream in = MealDbStub.class.getResourceAsStream("/mealdb/" + file)) {
            if (in == null) {
                throw new IllegalArgumentException("No recorded response " + file);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder json(String body) {
        return aResponse().withStatus(200).withHeader("Content-Type", "application/json").withBody(body);
    }
}
