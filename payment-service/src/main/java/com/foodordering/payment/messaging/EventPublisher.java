package com.foodordering.payment.messaging;

/** Publishes an event to the food.events exchange with the order id as correlation id. */
public interface EventPublisher {

    void publish(String routingKey, String orderId, Object event);
}
