package com.foodordering.menu.pricing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PriceRuleTest {

    private final PriceRule rule = new PriceRule(
            Map.of("Beef", new BigDecimal("15"), "Dessert", new BigDecimal("7.5")),
            new BigDecimal("12"));

    @ParameterizedTest(name = "{0} costs {1}")
    @CsvSource({"Beef, 15.00", "beef, 15.00", "DESSERT, 7.50"})
    @Tag("FR-3")
    @DisplayName("FR-3: a known category gets its own price, matched without regard to case")
    void knownCategoryPrice(String category, String expected) {
        assertThat(rule.priceFor(category)).isEqualByComparingTo(expected);
    }

    @Test
    @Tag("FR-3")
    @DisplayName("FR-3 (A-3): any other category, or none, gets the default price")
    void defaultPrice() {
        assertThat(rule.priceFor("Goat")).isEqualByComparingTo("12.00");
        assertThat(rule.priceFor(null)).isEqualByComparingTo("12.00");
    }

    @Test
    @Tag("FR-3")
    @DisplayName("FR-3 (A-3): prices are stored in USD with two decimals")
    void twoDecimals() {
        assertThat(rule.priceFor("Dessert").scale()).isEqualTo(2);
        assertThat(rule.priceFor("Other").scale()).isEqualTo(2);
    }
}
