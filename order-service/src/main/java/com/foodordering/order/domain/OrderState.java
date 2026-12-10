package com.foodordering.order.domain;

/**
 * State pattern (FR-13). Each state allows only the changes in the order lifecycle
 * table; every other change throws {@link InvalidTransitionException}.
 */
public interface OrderState {

    OrderStatus status();

    default void onPaymentSucceeded(Order order) {
        throw refuse("accept a successful payment");
    }

    default void onPaymentFailed(Order order) {
        throw refuse("accept a failed payment");
    }

    default void onKitchenPreparing(Order order) {
        throw refuse("start preparing");
    }

    default void onKitchenReady(Order order) {
        throw refuse("become ready");
    }

    default void onKitchenRejected(Order order) {
        throw refuse("be rejected by the kitchen");
    }

    default void requestCancel(Order order) {
        throw refuse("be cancelled");
    }

    default void onCancelConfirmed(Order order) {
        throw refuse("confirm a cancellation");
    }

    default void onCancelRefused(Order order, OrderStatus kitchenStatus) {
        throw refuse("refuse a cancellation");
    }

    private InvalidTransitionException refuse(String change) {
        return new InvalidTransitionException(status(), change);
    }

    /** Returns the state object for a stored status. */
    static OrderState of(OrderStatus status) {
        return switch (status) {
            case PENDING_PAYMENT -> PendingPaymentState.INSTANCE;
            case PAID -> PaidState.INSTANCE;
            case PREPARING -> PreparingState.INSTANCE;
            case READY -> ReadyState.INSTANCE;
            case CANCEL_REQUESTED -> CancelRequestedState.INSTANCE;
            case CANCELLED -> CancelledState.INSTANCE;
        };
    }
}
