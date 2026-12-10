package com.foodordering.order.domain;

/**
 * CANCEL_REQUESTED: becomes CANCELLED when the kitchen confirms or rejects the ticket,
 * or goes back to PREPARING / READY when the kitchen refuses.
 */
final class CancelRequestedState implements OrderState {

    static final CancelRequestedState INSTANCE = new CancelRequestedState();

    @Override
    public OrderStatus status() {
        return OrderStatus.CANCEL_REQUESTED;
    }

    @Override
    public void onCancelConfirmed(Order order) {
        order.cancel(CancellationReason.CUSTOMER_CANCELLED, "Kitchen confirmed the cancellation");
    }

    @Override
    public void onKitchenRejected(Order order) {
        order.cancel(CancellationReason.KITCHEN_REJECTED, "Kitchen rejected the order");
    }

    @Override
    public void onCancelRefused(Order order, OrderStatus kitchenStatus) {
        if (kitchenStatus == OrderStatus.READY) {
            order.changeState(ReadyState.INSTANCE, "Cancellation refused: order is already ready");
        } else if (kitchenStatus == OrderStatus.PREPARING) {
            order.changeState(PreparingState.INSTANCE, "Cancellation refused: preparation has started");
        } else {
            throw new InvalidTransitionException(status(), "go back to " + kitchenStatus);
        }
    }
}
