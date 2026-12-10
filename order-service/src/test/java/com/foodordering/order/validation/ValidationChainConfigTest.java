package com.foodordering.order.validation;

import com.foodordering.order.menu.MenuClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationChainConfigTest {

    @Configuration
    @Import({ValidationChainConfig.class, CustomerDetailsValidator.class, PaymentMethodValidator.class,
            ItemsValidator.class, AvailabilityValidator.class, OrderLimitValidator.class})
    static class Ctx {
        @Bean
        MenuClient menuClient() {
            return id -> Optional.empty();
        }
    }

    @Test
    @Tag("FR-7")
    @Tag("NFR-7")
    @DisplayName("FR-7/NFR-7: validator beans are linked automatically in the order Customer, Payment, Items, Availability, Limit")
    void chainIsLinkedInOrder() throws Exception {
        try (var context = new AnnotationConfigApplicationContext(Ctx.class)) {
            OrderValidator head = context.getBean("validationChain", OrderValidator.class);
            List<Class<?>> order = new ArrayList<>();
            var nextField = OrderValidator.class.getDeclaredField("next");
            nextField.setAccessible(true);
            for (OrderValidator v = head; v != null; v = (OrderValidator) nextField.get(v)) {
                order.add(v.getClass());
            }
            assertThat(order).containsExactly(CustomerDetailsValidator.class, PaymentMethodValidator.class,
                    ItemsValidator.class, AvailabilityValidator.class, OrderLimitValidator.class);
        }
    }
}
