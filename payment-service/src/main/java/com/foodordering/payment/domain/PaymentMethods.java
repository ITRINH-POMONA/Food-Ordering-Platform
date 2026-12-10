package com.foodordering.payment.domain;

/**
 * Names of the built-in payment methods. A method is a plain name (not an enum) so
 * that adding one needs only a new creator and processor (FR-15, NFR-7).
 */
public final class PaymentMethods {

    private PaymentMethods() {
    }

    public static final String CARD = "CARD";
    public static final String WALLET = "WALLET";
    public static final String CASH_ON_PICKUP = "CASH_ON_PICKUP";
}
