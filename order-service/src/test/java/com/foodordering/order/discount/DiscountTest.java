package com.foodordering.order.discount;

import com.foodordering.order.api.PlaceOrderRequest;
import com.foodordering.order.validation.OrderContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static com.foodordering.order.support.TestOrders.line;
import static com.foodordering.order.support.TestOrders.menuItem;
import static org.assertj.core.api.Assertions.assertThat;

/** Strategy pattern / FR-8. */
class DiscountTest {

    private final DiscountSelector selector = new DiscountSelector(
            List.of(new NoDiscount(), new PromoCodeDiscount(), new BulkOrderDiscount()));

    /** An order of `quantity` x $10.00 with an optional promo code. */
    private static OrderContext ctx(int quantity, String promo) {
        var request = new PlaceOrderRequest("c", null, List.of(line("m1", quantity)), "CARD", null, promo);
        OrderContext ctx = new OrderContext(request);
        ctx.addResolvedItem(menuItem("m1", "Item", "10.00", true));
        return ctx;
    }

    @Test
    @Tag("FR-8")
    @DisplayName("FR-8: WELCOME10 takes 10% off")
    void promoCode() {
        assertThat(selector.bestDiscount(ctx(2, "WELCOME10"))).isEqualByComparingTo("2.00");
        assertThat(selector.bestDiscount(ctx(2, "welcome10"))).isEqualByComparingTo("2.00");
    }

    @Test
    @Tag("FR-8")
    @DisplayName("FR-8: five or more items take 5% off; four items do not")
    void bulk() {
        assertThat(selector.bestDiscount(ctx(5, null))).isEqualByComparingTo("2.50");
        assertThat(selector.bestDiscount(ctx(4, null))).isEqualByComparingTo("0.00");
    }

    @Test
    @Tag("FR-8")
    @DisplayName("FR-8: five items counted across several lines qualify for the bulk discount")
    void bulkAcrossLines() {
        var request = new PlaceOrderRequest("c", null, List.of(line("a", 2), line("b", 3)), "CARD", null, null);
        OrderContext ctx = new OrderContext(request);
        ctx.addResolvedItem(menuItem("a", "A", "10.00", true));
        ctx.addResolvedItem(menuItem("b", "B", "10.00", true));
        assertThat(selector.bestDiscount(ctx)).isEqualByComparingTo("2.50");
    }

    @Test
    @Tag("FR-8")
    @DisplayName("FR-8: when both qualify, only the larger (10%) applies; they do not stack")
    void noStacking() {
        BigDecimal discount = selector.bestDiscount(ctx(6, "WELCOME10"));
        assertThat(discount).isEqualByComparingTo("6.00"); // 10% of 60, not 15%
    }

    @Test
    @Tag("FR-8")
    @DisplayName("FR-8: no discount applies when nothing qualifies, including an unknown promo code")
    void nothingQualifies() {
        assertThat(selector.bestDiscount(ctx(1, null))).isEqualByComparingTo("0.00");
        assertThat(selector.bestDiscount(ctx(1, "BOGUS"))).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Discounts are rounded to cents")
    void roundedToCents() {
        var request = new PlaceOrderRequest("c", null, List.of(line("m1", 1)), "CARD", null, "WELCOME10");
        OrderContext ctx = new OrderContext(request);
        ctx.addResolvedItem(menuItem("m1", "Item", "12.35", true));
        BigDecimal discount = selector.bestDiscount(ctx);
        assertThat(discount).isEqualByComparingTo("1.24");
        assertThat(discount.scale()).isEqualTo(2);
    }

    @Test
    @Tag("NFR-7")
    @DisplayName("NFR-7: a new discount rule is a new class handed to the selector; no existing class changes")
    void newRuleIsANewClass() {
        DiscountStrategy staffDiscount = new DiscountStrategy() {
            public boolean appliesTo(OrderContext ctx) {
                return "STAFF".equals(ctx.getRequest().promoCode());
            }

            public BigDecimal discountFor(BigDecimal subtotal, OrderContext ctx) {
                return subtotal.multiply(new BigDecimal("0.20"));
            }
        };
        DiscountSelector extended = new DiscountSelector(
                List.of(new NoDiscount(), new PromoCodeDiscount(), new BulkOrderDiscount(), staffDiscount));

        assertThat(extended.bestDiscount(ctx(1, "STAFF"))).isEqualByComparingTo("2.00");
    }
}
