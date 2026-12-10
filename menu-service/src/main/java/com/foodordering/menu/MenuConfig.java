package com.foodordering.menu;

import com.foodordering.menu.pricing.PriceRule;
import com.foodordering.menu.pricing.PricingProperties;
import com.foodordering.menu.source.MealDbAdapter;
import com.foodordering.menu.source.MealDbClient;
import com.foodordering.menu.source.MealDbProperties;
import com.foodordering.menu.source.MenuSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties({MealDbProperties.class, PricingProperties.class})
public class MenuConfig {

    @Bean
    public MenuSource menuSource(MealDbProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.timeout());
        factory.setReadTimeout(props.timeout());
        RestClient restClient = RestClient.builder()
                .baseUrl(props.urlWithKey())
                .requestFactory(factory)
                .build();
        return new MealDbAdapter(new MealDbClient(restClient));
    }

    @Bean
    public PriceRule priceRule(PricingProperties props) {
        return new PriceRule(props.categories(), props.defaultPrice());
    }
}
