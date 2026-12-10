package com.foodordering.order.api;

import java.util.List;

/**
 * Body of POST /api/orders (FR-6).
 *
 * @param customerId    who is ordering (A-2: there are no accounts)
 * @param paymentMethod CARD, WALLET or CASH_ON_PICKUP
 * @param cardToken     simulated card token for CARD; "tok_fail" is declined (A-4)
 * @param promoCode     optional, e.g. WELCOME10
 */
public record PlaceOrderRequest(
        String customerId,
        String customerName,
        List<Line> items,
        String paymentMethod,
        String cardToken,
        String promoCode) {

    public record Line(String menuItemId, Integer quantity) {
    }
}
