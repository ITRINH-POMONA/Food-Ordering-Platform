package com.foodordering.order.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodordering.contracts.events.KitchenEvent;
import com.foodordering.contracts.events.OrderEvent;
import com.foodordering.contracts.events.OrderLine;
import com.foodordering.contracts.events.OrderPaidEvent;
import com.foodordering.contracts.events.PaymentFailedEvent;
import com.foodordering.contracts.events.PaymentRefundedEvent;
import com.foodordering.contracts.events.PaymentSucceededEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.order.config.RabbitConfig;
import com.foodordering.order.domain.InvalidTransitionException;
import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderNotFoundException;
import com.foodordering.order.domain.OrderRepository;
import com.foodordering.order.domain.OrderStatus;
import com.foodordering.order.logging.Correlation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Applies payment and kitchen events to orders. A duplicate or late event that the
 * current state does not allow is logged and ignored (NFR-5), so it is harmless.
 */
@Component
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);

    private final OrderRepository repository;
    private final EventPublisher publisher;
    private final ObjectMapper objectMapper;

    private final Map<String, Route<?>> routes = Map.of(
            RoutingKeys.PAYMENT_SUCCEEDED, new Route<>(PaymentSucceededEvent.class, this::onPaymentSucceeded),
            RoutingKeys.PAYMENT_FAILED, new Route<>(PaymentFailedEvent.class, this::onPaymentFailed),
            RoutingKeys.PAYMENT_REFUNDED, new Route<>(PaymentRefundedEvent.class, this::onPaymentRefunded),
            RoutingKeys.KITCHEN_PREPARING, new Route<>(KitchenEvent.class, this::onKitchenPreparing),
            RoutingKeys.KITCHEN_READY, new Route<>(KitchenEvent.class, this::onKitchenReady),
            RoutingKeys.KITCHEN_REJECTED, new Route<>(KitchenEvent.class, this::onKitchenRejected),
            RoutingKeys.KITCHEN_CANCEL_CONFIRMED, new Route<>(KitchenEvent.class, this::onKitchenCancelConfirmed),
            RoutingKeys.KITCHEN_CANCEL_REFUSED, new Route<>(KitchenEvent.class, this::onKitchenCancelRefused));

    public OrderEventListener(OrderRepository repository, EventPublisher publisher, ObjectMapper objectMapper) {
        this.repository = repository;
        this.publisher = publisher;
        this.objectMapper = objectMapper;
    }

    /**
     * Entry point from RabbitMQ. Looks up the event type for the routing key, reads the
     * JSON body and runs the handler with the order id in the logging context (NFR-6).
     * One transaction covers the whole message, so a failure rolls back every change
     * before the message is retried and dead-lettered (FR-26).
     */
    @RabbitListener(queues = RabbitConfig.QUEUE)
    @Transactional
    public void receive(Message message) throws IOException {
        String key = message.getMessageProperties().getReceivedRoutingKey();
        Route<?> route = routes.get(key);
        if (route == null) {
            log.warn("Ignoring message with unexpected routing key {}", key);
            return;
        }
        route.handle(objectMapper, message.getBody());
    }

    @Transactional
    public void onPaymentSucceeded(PaymentSucceededEvent event) {
        Order order = load(event.orderId());
        if (apply(order, Order::onPaymentSucceeded, RoutingKeys.PAYMENT_SUCCEEDED)) {
            // The kitchen only hears about an order once it is PAID; the event carries the items.
            publisher.publish(RoutingKeys.ORDER_PAID, order.getOrderId(), paidEvent(order));
        }
    }

    @Transactional
    public void onPaymentFailed(PaymentFailedEvent event) {
        apply(load(event.orderId()), Order::onPaymentFailed, RoutingKeys.PAYMENT_FAILED);
    }

    @Transactional
    public void onPaymentRefunded(PaymentRefundedEvent event) {
        Order order = load(event.orderId());
        if (order.recordRefund()) {
            repository.save(order);
            log.info("Refund of {} recorded", event.amount());
        } else {
            log.info("Duplicate payment.refunded ignored");
        }
    }

    @Transactional
    public void onKitchenPreparing(KitchenEvent event) {
        apply(load(event.orderId()), Order::onKitchenPreparing, RoutingKeys.KITCHEN_PREPARING);
    }

    @Transactional
    public void onKitchenReady(KitchenEvent event) {
        apply(load(event.orderId()), Order::onKitchenReady, RoutingKeys.KITCHEN_READY);
    }

    @Transactional
    public void onKitchenRejected(KitchenEvent event) {
        apply(load(event.orderId()), Order::onKitchenRejected, RoutingKeys.KITCHEN_REJECTED);
    }

    @Transactional
    public void onKitchenCancelConfirmed(KitchenEvent event) {
        apply(load(event.orderId()), Order::onCancelConfirmed, RoutingKeys.KITCHEN_CANCEL_CONFIRMED);
    }

    @Transactional
    public void onKitchenCancelRefused(KitchenEvent event) {
        OrderStatus kitchenStatus = OrderStatus.valueOf(event.ticketStatus());
        apply(load(event.orderId()), o -> o.onCancelRefused(kitchenStatus), RoutingKeys.KITCHEN_CANCEL_REFUSED);
    }

    private Order load(String orderId) {
        // Unknown order: throw, so the message is retried and then dead-lettered (FR-26).
        return repository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    /** Applies a state change; a change the current state refuses is a harmless duplicate (NFR-5). */
    private boolean apply(Order order, Consumer<Order> change, String eventName) {
        OrderStatus before = order.status();
        try {
            change.accept(order);
        } catch (InvalidTransitionException e) {
            log.info("{} ignored: {}", eventName, e.getMessage());
            return false;
        }
        repository.save(order);
        log.info("{}: {} -> {}", eventName, before, order.status());
        return true;
    }

    private static OrderPaidEvent paidEvent(Order order) {
        List<OrderLine> lines = order.getItems().stream()
                .map(i -> new OrderLine(i.getMenuItemId(), i.getName(), i.getUnitPrice(), i.getQuantity()))
                .toList();
        return new OrderPaidEvent(order.getOrderId(), order.getCustomerId(), lines, Instant.now());
    }

    /** The routing keys this listener handles; they match the queue's bindings in RabbitConfig. */
    public Set<String> routingKeys() {
        return routes.keySet();
    }

    /** The event type for one routing key and the method that handles it. */
    private record Route<T extends OrderEvent>(Class<T> type, Consumer<T> handler) {

        void handle(ObjectMapper mapper, byte[] body) throws IOException {
            T event = mapper.readValue(body, type);
            try (Correlation ignored = Correlation.of(event.orderId())) {
                handler.accept(event);
            }
        }
    }
}
