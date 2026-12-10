package com.foodordering.payment.logging;

import org.slf4j.MDC;

/**
 * NFR-6: puts the order id into the logging context so every log line written
 * while handling that order carries it. Use with try-with-resources.
 */
public final class Correlation implements AutoCloseable {

    public static final String KEY = "orderId";

    private final String previous;

    private Correlation(String orderId) {
        this.previous = MDC.get(KEY);
        if (orderId != null) {
            MDC.put(KEY, orderId);
        }
    }

    public static Correlation of(String orderId) {
        return new Correlation(orderId);
    }

    @Override
    public void close() {
        if (previous == null) {
            MDC.remove(KEY);
        } else {
            MDC.put(KEY, previous);
        }
    }
}
