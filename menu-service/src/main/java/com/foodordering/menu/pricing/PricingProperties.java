package com.foodordering.menu.pricing;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.Map;

@ConfigurationProperties(prefix = "pricing")
public record PricingProperties(BigDecimal defaultPrice, Map<String, BigDecimal> categories) {

    public PricingProperties {
        if (defaultPrice == null) {
            defaultPrice = new BigDecimal("12.00");
        }
        if (categories == null) {
            categories = Map.of();
        }
    }
}
