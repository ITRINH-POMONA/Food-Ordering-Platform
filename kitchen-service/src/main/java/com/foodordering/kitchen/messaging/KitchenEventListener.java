package com.foodordering.kitchen.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodordering.contracts.events.OrderCancelRequestedEvent;
import com.foodordering.contracts.events.OrderEvent;
import com.foodordering.contracts.events.OrderPaidEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.kitchen.config.RabbitConfig;
import com.foodordering.kitchen.domain.KitchenService;
import com.foodordering.kitchen.logging.Correlation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Creates tickets for paid orders and answers cancellation requests. */
@Component
public class KitchenEventListener {

    private static final Logger log = LoggerFactory.getLogger(KitchenEventListener.class);

    private final KitchenService kitchenService;
    private final ObjectMapper objectMapper;

    private final Map<String, Route<?>> routes = Map.of(
            RoutingKeys.ORDER_PAID, new Route<>(OrderPaidEvent.class, this::onOrderPaid),
            RoutingKeys.ORDER_CANCEL_REQUESTED, new Route<>(OrderCancelRequestedEvent.class, this::onOrderCancelRequested));

    public KitchenEventListener(KitchenService kitchenService, ObjectMapper objectMapper) {
        this.kitchenService = kitchenService;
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

    public void onOrderPaid(OrderPaidEvent event) {
        kitchenService.createTicket(event);
    }

    public void onOrderCancelRequested(OrderCancelRequestedEvent event) {
        kitchenService.handleCancelRequest(event.orderId());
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
