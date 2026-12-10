package com.foodordering.order.domain;

public final class CancellationReason {

    private CancellationReason() {
    }

    public static final String PAYMENT_FAILED = "PAYMENT_FAILED";
    public static final String KITCHEN_REJECTED = "KITCHEN_REJECTED";
    public static final String CUSTOMER_CANCELLED = "CUSTOMER_CANCELLED";
}
