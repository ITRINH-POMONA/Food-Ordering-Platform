package com.foodordering.order.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodordering.contracts.events.KitchenEvent;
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

    public OrderEventListener(OrderRepository repository, EventPublisher publisher, ObjectMapper objectMapper) {
        this.repository = repository;
        this.publisher = publisher;
        this.objectMapper = objectMapper;
    }

    /** Entry point from RabbitMQ: dispatches on the routing key. */
    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void receive(Message message) throws IOException {
        String key = message.getMessageProperties().getReceivedRoutingKey();
        byte[] body = message.getBody();
        try (Correlation ignored = Correlation.of(message.getMessageProperties().getCorrelationId())) {
            switch (key) {
                case RoutingKeys.PAYMENT_SUCCEEDED -> onPaymentSucceeded(read(body, PaymentSucceededEvent.class));
                case RoutingKeys.PAYMENT_FAILED -> onPaymentFailed(read(body, PaymentFailedEvent.class));
                case RoutingKeys.PAYMENT_REFUNDED -> onPaymentRefunded(read(body, PaymentRefundedEvent.class));
                case RoutingKeys.KITCHEN_PREPARING -> onKitchenPreparing(read(body, KitchenEvent.class));
                case RoutingKeys.KITCHEN_READY -> onKitchenReady(read(body, KitchenEvent.class));
                case RoutingKeys.KITCHEN_REJECTED -> onKitchenRejected(read(body, KitchenEvent.class));
                case RoutingKeys.KITCHEN_CANCEL_CONFIRMED -> onKitchenCancelConfirmed(read(body, KitchenEvent.class));
                case RoutingKeys.KITCHEN_CANCEL_REFUSED -> onKitchenCancelRefused(read(body, KitchenEvent.class));
                default -> log.warn("Ignoring message with unexpected routing key {}", key);
            }
        }
    }

    @Transactional
    public void onPaymentSucceeded(PaymentSucceededEvent event) {
        Order order = load(event.orderId());
        if (apply(order, Order::onPaymentSucceeded, "payment.succeeded")) {
            // The kitchen only hears about an order once it is PAID; the event carries the items.
            publisher.publish(RoutingKeys.ORDER_PAID, order.getOrderId(), new OrderPaidEvent(
                    order.getOrderId(), order.getCustomerId(),
                    order.getItems().stream()
                            .map(i -> new OrderLine(i.getMenuItemId(), i.getName(), i.getUnitPrice(), i.getQuantity()))
                            .toList(),
                    Instant.now()));
        }
    }

    @Transactional
    public void onPaymentFailed(PaymentFailedEvent event) {
        apply(load(event.orderId()), Order::onPaymentFailed, "payment.failed");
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
        apply(load(event.orderId()), Order::onKitchenPreparing, "kitchen.preparing");
    }

    @Transactional
    public void onKitchenReady(KitchenEvent event) {
        apply(load(event.orderId()), Order::onKitchenReady, "kitchen.ready");
    }

    @Transactional
    public void onKitchenRejected(KitchenEvent event) {
        apply(load(event.orderId()), Order::onKitchenRejected, "kitchen.rejected");
    }

    @Transactional
    public void onKitchenCancelConfirmed(KitchenEvent event) {
        apply(load(event.orderId()), Order::onCancelConfirmed, "kitchen.cancel_confirmed");
    }

    @Transactional
    public void onKitchenCancelRefused(KitchenEvent event) {
        OrderStatus kitchenStatus = OrderStatus.valueOf(event.ticketStatus());
        apply(load(event.orderId()), o -> o.onCancelRefused(kitchenStatus), "kitchen.cancel_refused");
    }

    private Order load(String orderId) {
        // Unknown order: throw, so the message is retried and then dead-lettered (FR-26).
        return repository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    private boolean apply(Order order, Consumer<Order> change, String eventName) {
        try (Correlation ignored = Correlation.of(order.getOrderId())) {
            OrderStatus before = order.status();
            change.accept(order);
            repository.save(order);
            log.info("{}: {} -> {}", eventName, before, order.status());
            return true;
        } catch (InvalidTransitionException e) {
            log.info("{} ignored: {}", eventName, e.getMessage());
            return false;
        }
    }

    private <T> T read(byte[] body, Class<T> type) throws IOException {
        return objectMapper.readValue(body, type);
    }
}
