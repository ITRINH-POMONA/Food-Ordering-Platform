package com.foodordering.contracts.messaging;

/**
 * Names of the RabbitMQ exchange, routing keys and queues
 * (see Architecture_MessageTopology.puml).
 */
public final class Messaging {

    private Messaging() {
    }

    /** Topic exchange that carries every domain event. */
    public static final String EXCHANGE = "food.events";
    /** Dead-letter exchange and queue for messages that fail after retries (FR-26). */
    public static final String DEAD_LETTER_EXCHANGE = "food.dlx";
    public static final String DEAD_LETTER_QUEUE = "food.dead-letter";

    /** Header that carries the order id through every message (NFR-6). */
    public static final String CORRELATION_HEADER = "X-Correlation-Id";

    /** One durable queue per consuming service. */
    public static final class Queues {
        private Queues() {
        }

        public static final String ORDER = "order-service.queue";
        public static final String PAYMENT = "payment-service.queue";
        public static final String KITCHEN = "kitchen-service.queue";
    }

    /** Routing keys, one per event type. */
    public static final class RoutingKeys {
        private RoutingKeys() {
        }

        public static final String ORDER_PLACED = "order.placed";
        public static final String ORDER_PAID = "order.paid";
        public static final String ORDER_CANCEL_REQUESTED = "order.cancel_requested";

        public static final String PAYMENT_SUCCEEDED = "payment.succeeded";
        public static final String PAYMENT_FAILED = "payment.failed";
        public static final String PAYMENT_REFUNDED = "payment.refunded";

        public static final String KITCHEN_PREPARING = "kitchen.preparing";
        public static final String KITCHEN_READY = "kitchen.ready";
        public static final String KITCHEN_REJECTED = "kitchen.rejected";
        public static final String KITCHEN_CANCEL_CONFIRMED = "kitchen.cancel_confirmed";
        public static final String KITCHEN_CANCEL_REFUSED = "kitchen.cancel_refused";
    }
}
