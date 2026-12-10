package com.foodordering.menu.source;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.http.Fault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MealDbClientTest {

    private WireMockServer server;

    @BeforeEach
    void setUp() {
        server = MealDbStub.start();
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    @Tag("FR-5")
    @DisplayName("FR-5: a server error from TheMealDB becomes MealDbUnavailableException")
    void serverErrorIsUnavailable() {
        server.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(503)));
        MealDbClient client = MealDbStub.client(server, Duration.ofSeconds(2));

        assertThatThrownBy(() -> client.searchByName("chicken")).isInstanceOf(MealDbUnavailableException.class);
    }

    @Test
    @Tag("FR-5")
    @DisplayName("FR-5: a dropped connection becomes MealDbUnavailableException")
    void connectionResetIsUnavailable() {
        server.stubFor(get(anyUrl()).willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));
        MealDbClient client = MealDbStub.client(server, Duration.ofSeconds(2));

        assertThatThrownBy(() -> client.filterByCategory("Beef")).isInstanceOf(MealDbUnavailableException.class);
    }

    @Test
    @Tag("FR-5")
    @DisplayName("FR-5: a slow TheMealDB times out and becomes MealDbUnavailableException")
    void timeoutIsUnavailable() {
        server.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(200).withFixedDelay(1500)
                .withBody("{\"meals\":null}")));
        MealDbClient client = MealDbStub.client(server, Duration.ofMillis(300));

        assertThatThrownBy(() -> client.searchByName("chicken")).isInstanceOf(MealDbUnavailableException.class);
    }

    @Test
    @Tag("FR-5")
    @DisplayName("FR-5: an unreachable host becomes MealDbUnavailableException")
    void unreachableHostIsUnavailable() {
        int port = server.port();
        server.stop();
        MealDbClient client = new MealDbClient(org.springframework.web.client.RestClient.builder()
                .baseUrl("http://localhost:" + port + "/1").build());

        assertThatThrownBy(() -> client.searchByName("chicken")).isInstanceOf(MealDbUnavailableException.class);
    }
}
