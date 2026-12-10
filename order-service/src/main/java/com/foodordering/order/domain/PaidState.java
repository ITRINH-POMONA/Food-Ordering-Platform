package com.foodordering.order.domain;

/** PAID: may become PREPARING, CANCEL_REQUESTED, or CANCELLED (kitchen rejected). */
final class PaidState implements OrderState {

    static final PaidState INSTANCE = new PaidState();

    @Override
    public OrderStatus status() {
        return OrderStatus.PAID;
    }

    @Override
    public void onKitchenPreparing(Order order) {
        order.changeState(PreparingState.INSTANCE, "Kitchen started preparing");
    }

    @Override
    public void onKitchenRejected(Order order) {
        order.cancel(CancellationReason.KITCHEN_REJECTED, "Kitchen rejected the order");
    }

    @Override
    public void requestCancel(Order order) {
        order.changeState(CancelRequestedState.INSTANCE, "Customer requested cancellation");
    }
}
