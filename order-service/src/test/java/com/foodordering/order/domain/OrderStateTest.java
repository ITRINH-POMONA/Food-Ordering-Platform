package com.foodordering.order.domain;

import com.foodordering.order.support.TestOrders;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static com.foodordering.order.domain.OrderStatus.CANCELLED;
import static com.foodordering.order.domain.OrderStatus.CANCEL_REQUESTED;
import static com.foodordering.order.domain.OrderStatus.PAID;
import static com.foodordering.order.domain.OrderStatus.PENDING_PAYMENT;
import static com.foodordering.order.domain.OrderStatus.PREPARING;
import static com.foodordering.order.domain.OrderStatus.READY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * State pattern / FR-13: every allowed transition in the order lifecycle table succeeds,
 * every other one is refused, and the final states accept no change.
 */
class OrderStateTest {

    /** Every change an order can receive. */
    enum Change {
        PAYMENT_SUCCEEDED(Order::onPaymentSucceeded),
        PAYMENT_FAILED(Order::onPaymentFailed),
        KITCHEN_PREPARING(Order::onKitchenPreparing),
        KITCHEN_READY(Order::onKitchenReady),
        KITCHEN_REJECTED(Order::onKitchenRejected),
        REQUEST_CANCEL(Order::requestCancel),
        CANCEL_CONFIRMED(Order::onCancelConfirmed),
        CANCEL_REFUSED_PREPARING(o -> o.onCancelRefused(PREPARING)),
        CANCEL_REFUSED_READY(o -> o.onCancelRefused(READY));

        final Consumer<Order> action;

        Change(Consumer<Order> action) {
            this.action = action;
        }
    }

    /** The lifecycle table from the requirements, as (from, change) -> to. */
    private static final Map<OrderStatus, Map<Change, OrderStatus>> ALLOWED = Map.of(
            PENDING_PAYMENT, Map.of(Change.PAYMENT_SUCCEEDED, PAID, Change.PAYMENT_FAILED, CANCELLED),
            PAID, Map.of(Change.KITCHEN_PREPARING, PREPARING, Change.REQUEST_CANCEL, CANCEL_REQUESTED,
                    Change.KITCHEN_REJECTED, CANCELLED),
            PREPARING, Map.of(Change.KITCHEN_READY, READY),
            READY, Map.of(),
            CANCEL_REQUESTED, Map.of(Change.CANCEL_CONFIRMED, CANCELLED, Change.KITCHEN_REJECTED, CANCELLED,
                    Change.CANCEL_REFUSED_PREPARING, PREPARING, Change.CANCEL_REFUSED_READY, READY),
            CANCELLED, Map.of());

    /** The shortest list of changes that brings a new order to a status. */
    private static final Map<OrderStatus, List<Change>> PATH_TO = Map.of(
            PENDING_PAYMENT, List.of(),
            PAID, List.of(Change.PAYMENT_SUCCEEDED),
            PREPARING, List.of(Change.PAYMENT_SUCCEEDED, Change.KITCHEN_PREPARING),
            READY, List.of(Change.PAYMENT_SUCCEEDED, Change.KITCHEN_PREPARING, Change.KITCHEN_READY),
            CANCEL_REQUESTED, List.of(Change.PAYMENT_SUCCEEDED, Change.REQUEST_CANCEL),
            CANCELLED, List.of(Change.PAYMENT_FAILED));

    static Order orderIn(OrderStatus status) {
        Order order = TestOrders.newOrder();
        PATH_TO.get(status).forEach(c -> c.action.accept(order));
        assertThat(order.status()).isEqualTo(status);
        return order;
    }

    static Stream<Arguments> allowedTransitions() {
        List<Arguments> args = new ArrayList<>();
        ALLOWED.forEach((from, changes) -> changes.forEach((change, to) -> args.add(Arguments.of(from, change, to))));
        return args.stream();
    }

    static Stream<Arguments> refusedTransitions() {
        List<Arguments> args = new ArrayList<>();
        for (OrderStatus from : OrderStatus.values()) {
            for (Change change : Change.values()) {
                if (!ALLOWED.get(from).containsKey(change)) {
                    args.add(Arguments.of(from, change));
                }
            }
        }
        return args.stream();
    }

    @ParameterizedTest(name = "{0} --{1}--> {2}")
    @MethodSource("allowedTransitions")
    @Tag("FR-13")
    @DisplayName("FR-13: every allowed lifecycle transition succeeds and is recorded in the history")
    void allowedTransitionSucceeds(OrderStatus from, Change change, OrderStatus to) {
        Order order = orderIn(from);
        int historyBefore = order.getHistory().size();

        change.action.accept(order);

        assertThat(order.status()).isEqualTo(to);
        assertThat(order.getHistory()).hasSize(historyBefore + 1);
        assertThat(order.getHistory().get(historyBefore).getStatus()).isEqualTo(to);
    }

    @ParameterizedTest(name = "{0} refuses {1}")
    @MethodSource("refusedTransitions")
    @Tag("FR-13")
    @DisplayName("FR-13: every transition not in the lifecycle table is refused and changes nothing")
    void otherTransitionsAreRefused(OrderStatus from, Change change) {
        Order order = orderIn(from);
        int historyBefore = order.getHistory().size();

        assertThatThrownBy(() -> change.action.accept(order)).isInstanceOf(InvalidTransitionException.class);
        assertThat(order.status()).isEqualTo(from);
        assertThat(order.getHistory()).hasSize(historyBefore);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"READY", "CANCELLED"})
    @Tag("FR-13")
    @DisplayName("FR-13: the two final states, READY and CANCELLED, accept no change at all")
    void finalStatesAcceptNothing(OrderStatus finalStatus) {
        for (Change change : Change.values()) {
            Order order = orderIn(finalStatus);
            assertThatThrownBy(() -> change.action.accept(order)).isInstanceOf(InvalidTransitionException.class);
            assertThat(order.isFinal()).isTrue();
        }
    }

    @Test
    @Tag("FR-13")
    @DisplayName("FR-13: cancelling a READY order is refused (the example in the requirement)")
    void cancellingReadyOrderIsRefused() {
        Order order = orderIn(READY);
        assertThatThrownBy(order::requestCancel)
                .isInstanceOf(InvalidTransitionException.class)
                .hasMessageContaining("READY");
    }

    @Test
    @Tag("FR-16")
    @DisplayName("FR-16: a failed payment cancels the order with reason PAYMENT_FAILED")
    void paymentFailureReason() {
        Order order = TestOrders.newOrder();
        order.onPaymentFailed();
        assertThat(order.status()).isEqualTo(CANCELLED);
        assertThat(order.getCancellationReason()).isEqualTo(CancellationReason.PAYMENT_FAILED);
    }

    @Test
    @Tag("FR-21")
    @DisplayName("FR-21: a kitchen rejection cancels the order with reason KITCHEN_REJECTED")
    void kitchenRejectionReason() {
        Order order = orderIn(PAID);
        order.onKitchenRejected();
        assertThat(order.getCancellationReason()).isEqualTo(CancellationReason.KITCHEN_REJECTED);
    }

    /**
     * NFR-4: from any reachable state, the lifecycle always allows a path that ends in
     * READY or CANCELLED, and no other status is final.
     */
    @Test
    @Tag("NFR-4")
    @DisplayName("NFR-4: every state can reach READY or CANCELLED, and only those two are final")
    void everyOrderCanEndInReadyOrCancelled() {
        Set<OrderStatus> finals = EnumSet.of(READY, CANCELLED);
        for (OrderStatus status : OrderStatus.values()) {
            if (finals.contains(status)) {
                assertThat(ALLOWED.get(status)).as(status + " is final").isEmpty();
            } else {
                assertThat(reachableFrom(status)).as("from " + status).containsAnyElementsOf(finals);
                assertThat(ALLOWED.get(status)).as(status + " is not a dead end").isNotEmpty();
            }
        }
    }

    private static Set<OrderStatus> reachableFrom(OrderStatus start) {
        Set<OrderStatus> seen = EnumSet.noneOf(OrderStatus.class);
        List<OrderStatus> todo = new ArrayList<>(List.of(start));
        while (!todo.isEmpty()) {
            OrderStatus s = todo.remove(0);
            for (OrderStatus next : ALLOWED.get(s).values()) {
                if (seen.add(next)) {
                    todo.add(next);
                }
            }
        }
        return seen;
    }
}
