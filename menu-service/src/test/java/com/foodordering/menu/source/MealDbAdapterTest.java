package com.foodordering.menu.source;

import com.foodordering.menu.domain.MenuItem;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Adapter pattern: recorded TheMealDB responses map to the internal model. */
class MealDbAdapterTest {

    private WireMockServer server;
    private MealDbAdapter adapter;

    @BeforeEach
    void setUp() {
        server = MealDbStub.start();
        adapter = new MealDbAdapter(MealDbStub.client(server, Duration.ofSeconds(2)));
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    @Tag("FR-2")
    @Tag("NFR-9")
    @DisplayName("FR-2: a recorded search response maps to MenuItems with name, category, area and image")
    void mapsSearchResponseToMenuItems() {
        MealDbStub.stubSearch(server, "chicken", "search-chicken.json");

        List<MenuItem> items = adapter.search("chicken");

        assertThat(items).hasSize(3);
        MenuItem first = items.get(0);
        assertThat(first.getMealDbId()).isEqualTo("52795");
        assertThat(first.getName()).isEqualTo("Chicken Handi");
        assertThat(first.getCategory()).isEqualTo("Chicken");
        assertThat(first.getArea()).isEqualTo("Indian");
        assertThat(first.getImageUrl()).endsWith("wyxwsp1486979827.jpg");
        assertThat(first.getId()).isNotBlank().isNotEqualTo("52795");
        assertThat(first.isAvailable()).isTrue();
    }

    @Test
    @Tag("FR-2")
    @DisplayName("FR-2: an empty TheMealDB result ({\"meals\": null}) gives an empty list, not an error")
    void emptyResultGivesEmptyList() {
        MealDbStub.stubSearch(server, "nothing", "search-none.json");

        assertThat(adapter.search("nothing")).isEmpty();
    }

    @Test
    @Tag("FR-2")
    @DisplayName("FR-2: missing optional fields stay null and meals without id or name are skipped")
    void missingFieldsAreHandled() {
        MealDbStub.stubSearch(server, "mystery", "search-partial.json");

        List<MenuItem> items = adapter.search("mystery");

        assertThat(items).singleElement().satisfies(item -> {
            assertThat(item.getName()).isEqualTo("Mystery Stew");
            assertThat(item.getCategory()).isNull();
            assertThat(item.getArea()).isNull();
            assertThat(item.getImageUrl()).isNull();
        });
    }

    @Test
    @Tag("FR-1")
    @Tag("FR-2")
    @DisplayName("FR-1/FR-2: a category import fills in the category that filter.php leaves out")
    void categoryResultsGetTheRequestedCategory() {
        MealDbStub.stubCategory(server, "Seafood", "filter-seafood.json");

        List<MenuItem> items = adapter.byCategory("Seafood");

        assertThat(items).hasSize(2).allSatisfy(item -> assertThat(item.getCategory()).isEqualTo("Seafood"));
        assertThat(items).extracting(MenuItem::getName).contains("Cajun spiced fish tacos");
    }

    @Test
    @Tag("FR-2")
    @DisplayName("FR-2: no TheMealDB field name (idMeal, strMeal ...) appears in the internal MenuItem model")
    void internalModelHasNoExternalFieldNames() {
        List<String> externalNames = Arrays.stream(MealDbMeal.class.getRecordComponents())
                .map(RecordComponent::getName).toList();
        List<String> internalFields = Arrays.stream(MenuItem.class.getDeclaredFields())
                .map(java.lang.reflect.Field::getName).toList();

        assertThat(internalFields).doesNotContainAnyElementsOf(externalNames);
    }
}
