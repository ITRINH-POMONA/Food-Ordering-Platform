package com.foodordering.payment.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodordering.contracts.events.KitchenEvent;
import com.foodordering.contracts.events.OrderEvent;
import com.foodordering.contracts.events.OrderPlacedEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.payment.config.RabbitConfig;
import com.foodordering.payment.domain.PaymentService;
import com.foodordering.payment.logging.Correlation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Charges placed orders and refunds orders the kitchen rejected or cancelled. */
@Component
public class PaymentEventListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventListener.class);

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    private final Map<String, Route<?>> routes = Map.of(
            RoutingKeys.ORDER_PLACED, new Route<>(OrderPlacedEvent.class, this::onOrderPlaced),
            RoutingKeys.KITCHEN_REJECTED, new Route<>(KitchenEvent.class, this::onKitchenRejected),
            RoutingKeys.KITCHEN_CANCEL_CONFIRMED, new Route<>(KitchenEvent.class, this::onKitchenCancelConfirmed));

    public PaymentEventListener(PaymentService paymentService, ObjectMapper objectMapper) {
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
    }

    /** Entry point from RabbitMQ: reads the event for the routing key and handles it (NFR-6 logging context). */
    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void receive(Message message) throws IOException {
        String key = message.getMessageProperties().getReceivedRoutingKey();
        Route<?> route = routes.get(key);
        if (route == null) {
            log.warn("Ignoring message with unexpected routing key {}", key);
            return;
        }
        route.handle(objectMapper, message.getBody());
    }

    public void onOrderPlaced(OrderPlacedEvent event) {
        paymentService.process(event);
    }

    public void onKitchenRejected(KitchenEvent event) {
        paymentService.refund(event.orderId());
    }

    public void onKitchenCancelConfirmed(KitchenEvent event) {
        paymentService.refund(event.orderId());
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
