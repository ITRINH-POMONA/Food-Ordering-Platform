package com.foodordering.order.validation;

/**
 * Chain of Responsibility (FR-7). Each validator checks one rule; the chain stops
 * at the first rule that fails and returns its reason.
 */
public abstract class OrderValidator {

    private OrderValidator next;

    /** Links the next validator and returns it, so a chain can be built fluently. */
    public OrderValidator setNext(OrderValidator next) {
        this.next = next;
        return next;
    }

    public ValidationResult validate(OrderContext ctx) {
        ValidationResult result = check(ctx);
        if (!result.valid() || next == null) {
            return result;
        }
        return next.validate(ctx);
    }

    protected abstract ValidationResult check(OrderContext ctx);
}
