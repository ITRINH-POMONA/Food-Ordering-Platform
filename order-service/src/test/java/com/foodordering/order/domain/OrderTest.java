package com.foodordering.order.domain;

import com.foodordering.order.support.TestOrders;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class OrderTest {

    @Test
    @Tag("FR-10")
    @DisplayName("FR-10: a new order starts as PENDING_PAYMENT with one history entry")
    void newOrderIsPendingPayment() {
        Order order = TestOrders.newOrder();

        assertThat(order.status()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(order.getOrderId()).isNotBlank();
        assertThat(order.getHistory()).singleElement()
                .satisfies(h -> assertThat(h.getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT));
    }

    @Test
    @Tag("FR-9")
    @DisplayName("FR-9: each order item keeps the name and unit price it had when ordered")
    void itemSnapshot() {
        Order order = TestOrders.newOrder();
        OrderItem item = order.getItems().get(0);

        assertThat(item.getName()).isEqualTo("Chicken Handi");
        assertThat(item.getUnitPrice()).isEqualByComparingTo("13.00");
        assertThat(item.lineTotal()).isEqualByComparingTo("26.00");
    }

    @Test
    @DisplayName("total = subtotal - discount")
    void totalIsSubtotalMinusDiscount() {
        Order order = new Order("c", null, "CASH_ON_PICKUP", "WELCOME10",
                java.util.List.of(new OrderItem("m", "x", new BigDecimal("10.00"), 1)),
                new BigDecimal("10.00"), new BigDecimal("1.00"));
        assertThat(order.getTotal()).isEqualByComparingTo("9.00");
    }

    @Test
    @Tag("FR-11")
    @Tag("FR-17")
    @DisplayName("FR-11/FR-17: a refund is recorded once in the status history; a duplicate is ignored")
    void refundRecordedOnce() {
        Order order = TestOrders.newOrder();
        order.onPaymentSucceeded();
        order.onKitchenRejected();
        int size = order.getHistory().size();

        assertThat(order.recordRefund()).isTrue();
        assertThat(order.recordRefund()).isFalse();

        assertThat(order.isRefunded()).isTrue();
        assertThat(order.getHistory()).hasSize(size + 1);
        assertThat(order.getHistory().get(size).getNote()).contains("refunded");
    }
}
