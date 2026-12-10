package com.foodordering.menu.domain;

import com.foodordering.menu.pricing.PriceRule;
import com.foodordering.menu.source.MealDbUnavailableException;
import com.foodordering.menu.source.MenuSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** MenuService against an in-memory H2 database and a fake MenuSource (no internet, NFR-9). */
@DataJpaTest
@ActiveProfiles("test")
class MenuServiceTest {

    @Autowired
    private MenuItemRepository repository;

    private FakeMenuSource source;
    private MenuService service;

    @BeforeEach
    void setUp() {
        source = new FakeMenuSource();
        PriceRule priceRule = new PriceRule(Map.of("Chicken", new BigDecimal("13.00")), new BigDecimal("12.00"));
        service = new MenuService(repository, source, priceRule);
    }

    @Test
    @Tag("FR-1")
    @Tag("FR-3")
    @DisplayName("FR-1/FR-3: importing by search term saves the meals as priced menu items")
    void importBySearchTermSavesPricedItems() {
        source.results = List.of(meal("1", "Chicken Handi", "Chicken"), meal("2", "Beef Stew", "Beef"));

        int imported = service.importMeals("chicken", null);

        assertThat(imported).isEqualTo(2);
        assertThat(repository.findAll()).extracting(MenuItem::getName, MenuItem::getPrice)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("Chicken Handi", new BigDecimal("13.00")),
                        org.assertj.core.groups.Tuple.tuple("Beef Stew", new BigDecimal("12.00")));
        assertThat(source.lastQuery).isEqualTo("chicken");
    }

    @Test
    @Tag("FR-1")
    @DisplayName("FR-1: importing by category asks the source for that category")
    void importByCategory() {
        source.results = List.of(meal("7", "Fish Pie", "Seafood"));

        service.importMeals(null, "Seafood");

        assertThat(source.lastCategory).isEqualTo("Seafood");
        assertThat(repository.findAll()).hasSize(1);
    }

    @Test
    @Tag("FR-1")
    @DisplayName("FR-1: re-importing a meal updates it in place and keeps its id and availability")
    void reimportUpdatesInPlace() {
        source.results = List.of(meal("1", "Chicken Handi", "Chicken"));
        service.importMeals("chicken", null);
        MenuItem stored = repository.findAll().get(0);
        service.setAvailability(stored.getId(), false);

        source.results = List.of(meal("1", "Chicken Handi (new)", "Chicken"));
        service.importMeals("chicken", null);

        assertThat(repository.findAll()).singleElement().satisfies(item -> {
            assertThat(item.getId()).isEqualTo(stored.getId());
            assertThat(item.getName()).isEqualTo("Chicken Handi (new)");
            assertThat(item.isAvailable()).isFalse();
        });
    }

    @Test
    @Tag("FR-4")
    @DisplayName("FR-4: the menu can be listed, searched by name and filtered by category")
    void listSearchAndFilter() {
        source.results = List.of(meal("1", "Chicken Handi", "Chicken"), meal("2", "Chicken Pie", "Pie"),
                meal("3", "Beef Stew", "Beef"));
        service.importMeals("x", null);

        assertThat(service.listMenu(null, null)).hasSize(3);
        assertThat(service.listMenu(null, "chicken")).extracting(MenuItem::getName)
                .containsExactly("Chicken Handi", "Chicken Pie");
        assertThat(service.listMenu("beef", null)).extracting(MenuItem::getName).containsExactly("Beef Stew");
        assertThat(service.listMenu("Pie", "chick")).extracting(MenuItem::getName).containsExactly("Chicken Pie");
    }

    @Test
    @Tag("FR-5")
    @DisplayName("FR-5: when TheMealDB is down, the import fails clearly and stored items are still served")
    void outageKeepsStoredMenu() {
        source.results = List.of(meal("1", "Chicken Handi", "Chicken"));
        service.importMeals("chicken", null);
        source.failWith = new MealDbUnavailableException("down", null);

        assertThatThrownBy(() -> service.importMeals("beef", null)).isInstanceOf(MealDbUnavailableException.class);
        assertThat(service.listMenu(null, null)).extracting(MenuItem::getName).containsExactly("Chicken Handi");
    }

    @Test
    @DisplayName("getItem throws MenuItemNotFoundException for an unknown id")
    void unknownItem() {
        assertThatThrownBy(() -> service.getItem("nope")).isInstanceOf(MenuItemNotFoundException.class);
    }

    private static MenuItem meal(String mealDbId, String name, String category) {
        return new MenuItem(mealDbId, name, category, "Area", "http://img/" + mealDbId);
    }

    /** Hand-written fake MenuSource. */
    static class FakeMenuSource implements MenuSource {
        List<MenuItem> results = List.of();
        RuntimeException failWith;
        String lastQuery;
        String lastCategory;

        @Override
        public List<MenuItem> search(String query) {
            lastQuery = query;
            return answer();
        }

        @Override
        public List<MenuItem> byCategory(String category) {
            lastCategory = category;
            return answer();
        }

        private List<MenuItem> answer() {
            if (failWith != null) {
                throw failWith;
            }
            // fresh copies so each import gets new (unsaved) objects, as the real adapter does
            return results.stream().map(m -> new MenuItem(m.getMealDbId(), m.getName(), m.getCategory(),
                    m.getArea(), m.getImageUrl())).toList();
        }
    }
}
