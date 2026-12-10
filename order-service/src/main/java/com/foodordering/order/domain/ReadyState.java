package com.foodordering.order.domain;

/** READY: final, no changes allowed. */
final class ReadyState implements OrderState {

    static final ReadyState INSTANCE = new ReadyState();

    @Override
    public OrderStatus status() {
        return OrderStatus.READY;
    }
}
