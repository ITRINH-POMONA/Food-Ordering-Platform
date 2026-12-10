package com.foodordering.order.command;

import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.order.domain.InvalidTransitionException;
import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderNotFoundException;
import com.foodordering.order.domain.OrderRepository;
import com.foodordering.order.domain.OrderStatus;
import com.foodordering.order.support.InMemoryOrders;
import com.foodordering.order.support.RecordingPublisher;
import com.foodordering.order.support.TestOrders;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Command pattern / FR-12. */
class CancelOrderCommandTest {

    private final OrderRepository repository = InMemoryOrders.create();
    private final RecordingPublisher publisher = new RecordingPublisher();

    private Order saved(Order order) {
        return repository.save(order);
    }

    @Test
    @Tag("FR-12")
    @DisplayName("FR-12: cancelling a PAID order moves it to CANCEL_REQUESTED and asks the kitchen")
    void cancelPaidOrder() {
        Order order = TestOrders.newOrder();
        order.onPaymentSucceeded();
        saved(order);

        Order result = new CancelOrderCommand(order.getOrderId(), repository, publisher).execute();

        assertThat(result.status()).isEqualTo(OrderStatus.CANCEL_REQUESTED);
        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.ORDER_CANCEL_REQUESTED);
    }

    @Test
    @Tag("FR-12")
    @Tag("FR-13")
    @DisplayName("FR-12/FR-13: an order already PREPARING can not be cancelled, and nothing is published")
    void cannotCancelOncePreparing() {
        Order order = TestOrders.newOrder();
        order.onPaymentSucceeded();
        order.onKitchenPreparing();
        saved(order);

        assertThatThrownBy(() -> new CancelOrderCommand(order.getOrderId(), repository, publisher).execute())
                .isInstanceOf(InvalidTransitionException.class);
        assertThat(publisher.published).isEmpty();
        assertThat(repository.findById(order.getOrderId()).orElseThrow().status()).isEqualTo(OrderStatus.PREPARING);
    }

    @Test
    @Tag("FR-12")
    @DisplayName("FR-12: an order still PENDING_PAYMENT is not a paid order and can not be cancelled")
    void cannotCancelUnpaid() {
        Order order = saved(TestOrders.newOrder());

        assertThatThrownBy(() -> new CancelOrderCommand(order.getOrderId(), repository, publisher).execute())
                .isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    @DisplayName("Cancelling an unknown order throws OrderNotFoundException")
    void unknownOrder() {
        assertThatThrownBy(() -> new CancelOrderCommand("nope", repository, publisher).execute())
                .isInstanceOf(OrderNotFoundException.class);
    }
}
