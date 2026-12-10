package com.foodordering.order.command;

import com.foodordering.contracts.events.OrderCancelRequestedEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderNotFoundException;
import com.foodordering.order.domain.OrderRepository;
import com.foodordering.order.messaging.EventPublisher;

import java.time.Instant;

/**
 * FR-12: asks the kitchen to cancel a PAID order. Any other state throws
 * InvalidTransitionException (FR-13), which the API turns into 409.
 */
public class CancelOrderCommand implements OrderCommand {

    private final String orderId;
    private final OrderRepository repository;
    private final EventPublisher publisher;

    public CancelOrderCommand(String orderId, OrderRepository repository, EventPublisher publisher) {
        this.orderId = orderId;
        this.repository = repository;
        this.publisher = publisher;
    }

    @Override
    public Order execute() {
        Order order = repository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
        order.requestCancel();
        Order saved = repository.save(order);
        publisher.publish(RoutingKeys.ORDER_CANCEL_REQUESTED, orderId,
                new OrderCancelRequestedEvent(orderId, Instant.now()));
        return saved;
    }
}
