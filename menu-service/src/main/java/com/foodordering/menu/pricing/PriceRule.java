package com.foodordering.menu.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * A-3 / FR-3: TheMealDB has no prices, so each item gets a fixed price per category,
 * with a default for any other category. Prices are in USD with two decimals.
 */
public class PriceRule {

    private final Map<String, BigDecimal> pricesByCategory;
    private final BigDecimal defaultPrice;

    public PriceRule(Map<String, BigDecimal> pricesByCategory, BigDecimal defaultPrice) {
        this.pricesByCategory = pricesByCategory.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        e -> e.getKey().toLowerCase(Locale.ROOT),
                        e -> usd(e.getValue())));
        this.defaultPrice = usd(defaultPrice);
    }

    public BigDecimal priceFor(String category) {
        if (category == null) {
            return defaultPrice;
        }
        return pricesByCategory.getOrDefault(category.toLowerCase(Locale.ROOT), defaultPrice);
    }

    private static BigDecimal usd(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
