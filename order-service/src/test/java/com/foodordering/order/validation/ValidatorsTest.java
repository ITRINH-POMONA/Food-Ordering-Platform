package com.foodordering.order.validation;

import com.foodordering.contracts.rest.MenuItemDto;
import com.foodordering.order.api.PlaceOrderRequest;
import com.foodordering.order.menu.MenuClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.foodordering.order.support.TestOrders.line;
import static com.foodordering.order.support.TestOrders.menuItem;
import static org.assertj.core.api.Assertions.assertThat;

/** Chain of Responsibility / FR-7. */
class ValidatorsTest {

    private final Map<String, MenuItemDto> menu = Map.of(
            "m1", menuItem("m1", "Chicken Handi", "13.00", true),
            "m2", menuItem("m2", "Fish Pie", "25.00", false),
            "big", menuItem("big", "Feast", "100.00", true));
    private final List<String> menuLookups = new ArrayList<>();
    private final MenuClient menuClient = id -> {
        menuLookups.add(id);
        return Optional.ofNullable(menu.get(id));
    };

    private OrderValidator chain;

    @BeforeEach
    void buildChain() {
        chain = new CustomerDetailsValidator();
        chain.setNext(new PaymentMethodValidator())
                .setNext(new ItemsValidator())
                .setNext(new AvailabilityValidator(menuClient))
                .setNext(new OrderLimitValidator());
    }

    private static PlaceOrderRequest req(String customer, String method, List<PlaceOrderRequest.Line> lines) {
        return new PlaceOrderRequest(customer, "Ada", lines, method, null, null);
    }

    private ValidationResult validate(PlaceOrderRequest request) {
        return chain.validate(new OrderContext(request));
    }

    @Nested
    class EachRule {

        @ParameterizedTest
        @ValueSource(strings = {"", "  "})
        @Tag("FR-7")
        @DisplayName("FR-7: an order without customer details is rejected")
        void missingCustomer(String customer) {
            assertThat(validate(req(customer, "CARD", List.of(line("m1", 1)))).reason())
                    .contains("Customer details");
            assertThat(validate(req(null, "CARD", List.of(line("m1", 1)))).valid()).isFalse();
        }

        @Test
        @Tag("FR-6")
        @DisplayName("FR-6: an order without a payment method is rejected")
        void missingPaymentMethod() {
            assertThat(validate(req("c", " ", List.of(line("m1", 1)))).reason()).contains("payment method");
        }

        @Test
        @Tag("FR-7")
        @DisplayName("FR-7: an order with no items is rejected")
        void noItems() {
            assertThat(validate(req("c", "CARD", List.of())).reason()).contains("at least one item");
            assertThat(validate(req("c", "CARD", null)).reason()).contains("at least one item");
        }

        @ParameterizedTest(name = "quantity {0} is rejected")
        @ValueSource(ints = {0, -1, 11, 100})
        @Tag("FR-7")
        @DisplayName("FR-7: a quantity outside 1..10 is rejected")
        void quantityOutOfRange(int quantity) {
            assertThat(validate(req("c", "CARD", List.of(line("m1", quantity)))).reason())
                    .contains("must be from 1 to 10");
        }

        @ParameterizedTest(name = "quantity {0} is accepted")
        @ValueSource(ints = {1, 10})
        @Tag("FR-7")
        @DisplayName("FR-7: quantities 1 and 10 (the boundaries) are accepted")
        void quantityBoundaries(int quantity) {
            assertThat(validate(req("c", "CARD", List.of(line("m1", quantity)))).valid()).isTrue();
        }

        @Test
        @Tag("FR-7")
        @DisplayName("FR-7: an item that does not exist is rejected")
        void unknownItem() {
            assertThat(validate(req("c", "CARD", List.of(line("nope", 1)))).reason())
                    .isEqualTo("Menu item nope does not exist");
        }

        @Test
        @Tag("FR-7")
        @DisplayName("FR-7: an item that is not available is rejected")
        void unavailableItem() {
            assertThat(validate(req("c", "CARD", List.of(line("m2", 1)))).reason())
                    .isEqualTo("Menu item 'Fish Pie' is not available");
        }

        @Test
        @Tag("FR-7")
        @DisplayName("FR-7: an order over $200 is rejected; exactly $200 is accepted")
        void orderLimit() {
            assertThat(validate(req("c", "CARD", List.of(line("big", 2)))).valid()).isTrue();
            assertThat(validate(req("c", "CARD", List.of(line("big", 2), line("m1", 1)))).reason())
                    .contains("exceeds the $200.00 limit");
        }
    }

    @Test
    @Tag("FR-7")
    @DisplayName("FR-7: the chain stops at the first failing rule and returns its reason")
    void stopsAtFirstFailure() {
        // Fails both "customer details" and "at least one item": only the first is reported.
        ValidationResult result = validate(req("", "CARD", List.of()));

        assertThat(result.reason()).contains("Customer details");
        assertThat(menuLookups).isEmpty();
    }

    @Test
    @Tag("FR-7")
    @DisplayName("FR-7: a quantity error is reported before the item is looked up in the menu")
    void quantityCheckedBeforeMenuLookup() {
        validate(req("c", "CARD", List.of(line("nope", 0))));
        assertThat(menuLookups).isEmpty();
    }

    @Test
    @Tag("FR-7")
    @DisplayName("FR-7: a valid order passes every link and its menu items are resolved for pricing")
    void validOrderPasses() {
        OrderContext ctx = new OrderContext(req("c", "CARD", List.of(line("m1", 2))));

        ValidationResult result = chain.validate(ctx);

        assertThat(result.valid()).isTrue();
        assertThat(ctx.resolvedItem("m1").name()).isEqualTo("Chicken Handi");
        assertThat(ctx.subtotal()).isEqualByComparingTo("26.00");
    }

    @Test
    @Tag("NFR-7")
    @DisplayName("NFR-7: a new rule is added by linking a new class, with no change to existing validators")
    void newRuleIsJustANewClass() {
        OrderValidator noFridays = new OrderValidator() {
            @Override
            protected ValidationResult check(OrderContext ctx) {
                return ValidationResult.fail("Closed today");
            }
        };
        OrderValidator head = new CustomerDetailsValidator();
        head.setNext(new ItemsValidator()).setNext(noFridays);

        assertThat(head.validate(new OrderContext(req("c", "CARD", List.of(line("m1", 1))))).reason())
                .isEqualTo("Closed today");
    }
}
