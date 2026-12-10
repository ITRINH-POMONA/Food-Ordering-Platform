package com.foodordering.order.domain;

public enum OrderStatus {
    PENDING_PAYMENT,
    PAID,
    PREPARING,
    READY,
    CANCEL_REQUESTED,
    CANCELLED
}
