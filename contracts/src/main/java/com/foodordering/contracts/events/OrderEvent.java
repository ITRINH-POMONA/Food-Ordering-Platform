package com.foodordering.contracts.events;

/**
 * Every event in the saga is about one order. Listeners use this to put the
 * order id into the logging context (NFR-6) without knowing the event type.
 */
public interface OrderEvent {

    String orderId();
}
