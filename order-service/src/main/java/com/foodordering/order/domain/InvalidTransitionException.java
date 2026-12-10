package com.foodordering.order.domain;

/** FR-13: a change that the order's current state does not allow. */
public class InvalidTransitionException extends RuntimeException {

    private final OrderStatus from;
    private final String change;

    public InvalidTransitionException(OrderStatus from, String change) {
        super("Order in state " + from + " can not " + change);
        this.from = from;
        this.change = change;
    }

    public OrderStatus getFrom() {
        return from;
    }

    public String getChange() {
        return change;
    }
}
