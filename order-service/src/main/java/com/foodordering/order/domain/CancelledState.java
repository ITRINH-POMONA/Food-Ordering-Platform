package com.foodordering.order.domain;

/** CANCELLED: final, no changes allowed. */
final class CancelledState implements OrderState {

    static final CancelledState INSTANCE = new CancelledState();

    @Override
    public OrderStatus status() {
        return OrderStatus.CANCELLED;
    }
}
