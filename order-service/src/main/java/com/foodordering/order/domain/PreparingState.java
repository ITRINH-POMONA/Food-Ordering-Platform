package com.foodordering.order.domain;

/** PREPARING: may only become READY. */
final class PreparingState implements OrderState {

    static final PreparingState INSTANCE = new PreparingState();

    @Override
    public OrderStatus status() {
        return OrderStatus.PREPARING;
    }

    @Override
    public void onKitchenReady(Order order) {
        order.changeState(ReadyState.INSTANCE, "Ready for pickup");
    }
}
