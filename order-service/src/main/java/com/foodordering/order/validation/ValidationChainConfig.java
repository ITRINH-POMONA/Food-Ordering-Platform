package com.foodordering.order.validation;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Links every OrderValidator bean into one chain, in @Order order. Adding a rule
 * means adding one @Component class; nothing here changes (NFR-7).
 */
@Configuration
public class ValidationChainConfig {

    @Bean
    public OrderValidator validationChain(List<OrderValidator> validators) {
        // Spring injects the list already sorted by @Order.
        OrderValidator head = validators.get(0);
        OrderValidator current = head;
        for (int i = 1; i < validators.size(); i++) {
            current = current.setNext(validators.get(i));
        }
        return head;
    }
}
