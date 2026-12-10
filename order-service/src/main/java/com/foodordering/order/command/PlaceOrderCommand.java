package com.foodordering.order.command;

import com.foodordering.contracts.events.OrderPlacedEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderRepository;
import com.foodordering.order.messaging.EventPublisher;

import java.time.Instant;

/**
 * Saves a new order as PENDING_PAYMENT and publishes order.placed (FR-10, FR-14).
 * The card token is passed through to Payment and never stored here.
 */
public class PlaceOrderCommand implements OrderCommand {

    private final Order order;
    private final String cardToken;
    private final OrderRepository repository;
    private final EventPublisher publisher;

    public PlaceOrderCommand(Order order, String cardToken, OrderRepository repository, EventPublisher publisher) {
        this.order = order;
        this.cardToken = cardToken;
        this.repository = repository;
        this.publisher = publisher;
    }

    @Override
    public Order execute() {
        Order saved = repository.save(order);
        publisher.publish(RoutingKeys.ORDER_PLACED, saved.getOrderId(), new OrderPlacedEvent(
                saved.getOrderId(), saved.getCustomerId(), saved.getTotal(),
                saved.getPaymentMethod(), cardToken, Instant.now()));
        return saved;
    }
}
