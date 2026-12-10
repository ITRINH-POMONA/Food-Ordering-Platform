package com.foodordering.order.domain;

/** PENDING_PAYMENT: may become PAID or CANCELLED (payment failed). */
final class PendingPaymentState implements OrderState {

    static final PendingPaymentState INSTANCE = new PendingPaymentState();

    @Override
    public OrderStatus status() {
        return OrderStatus.PENDING_PAYMENT;
    }

    @Override
    public void onPaymentSucceeded(Order order) {
        order.changeState(PaidState.INSTANCE, "Payment succeeded");
    }

    @Override
    public void onPaymentFailed(Order order) {
        order.cancel(CancellationReason.PAYMENT_FAILED, "Payment failed");
    }
}
