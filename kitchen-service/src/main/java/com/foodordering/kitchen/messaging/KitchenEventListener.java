package com.foodordering.kitchen.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodordering.contracts.events.OrderCancelRequestedEvent;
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

@Component
public class KitchenEventListener {

    private static final Logger log = LoggerFactory.getLogger(KitchenEventListener.class);

    private final KitchenService kitchenService;
    private final ObjectMapper objectMapper;

    public KitchenEventListener(KitchenService kitchenService, ObjectMapper objectMapper) {
        this.kitchenService = kitchenService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void receive(Message message) throws IOException {
        String key = message.getMessageProperties().getReceivedRoutingKey();
        try (Correlation ignored = Correlation.of(message.getMessageProperties().getCorrelationId())) {
            switch (key) {
                case RoutingKeys.ORDER_PAID ->
                        onOrderPaid(objectMapper.readValue(message.getBody(), OrderPaidEvent.class));
                case RoutingKeys.ORDER_CANCEL_REQUESTED ->
                        onOrderCancelRequested(
                                objectMapper.readValue(message.getBody(), OrderCancelRequestedEvent.class));
                default -> log.warn("Ignoring message with unexpected routing key {}", key);
            }
        }
    }

    public void onOrderPaid(OrderPaidEvent event) {
        try (Correlation ignored = Correlation.of(event.orderId())) {
            kitchenService.createTicket(event);
        }
    }

    public void onOrderCancelRequested(OrderCancelRequestedEvent event) {
        try (Correlation ignored = Correlation.of(event.orderId())) {
            kitchenService.handleCancelRequest(event.orderId());
        }
    }
}
