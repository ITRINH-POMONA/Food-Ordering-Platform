package com.foodordering.payment.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodordering.contracts.events.KitchenEvent;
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

@Component
public class PaymentEventListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventListener.class);

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    public PaymentEventListener(PaymentService paymentService, ObjectMapper objectMapper) {
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void receive(Message message) throws IOException {
        String key = message.getMessageProperties().getReceivedRoutingKey();
        try (Correlation ignored = Correlation.of(message.getMessageProperties().getCorrelationId())) {
            switch (key) {
                case RoutingKeys.ORDER_PLACED ->
                        onOrderPlaced(objectMapper.readValue(message.getBody(), OrderPlacedEvent.class));
                case RoutingKeys.KITCHEN_REJECTED ->
                        onKitchenRejected(objectMapper.readValue(message.getBody(), KitchenEvent.class));
                case RoutingKeys.KITCHEN_CANCEL_CONFIRMED ->
                        onKitchenCancelConfirmed(objectMapper.readValue(message.getBody(), KitchenEvent.class));
                default -> log.warn("Ignoring message with unexpected routing key {}", key);
            }
        }
    }

    public void onOrderPlaced(OrderPlacedEvent event) {
        try (Correlation ignored = Correlation.of(event.orderId())) {
            paymentService.process(event);
        }
    }

    public void onKitchenRejected(KitchenEvent event) {
        try (Correlation ignored = Correlation.of(event.orderId())) {
            paymentService.refund(event.orderId());
        }
    }

    public void onKitchenCancelConfirmed(KitchenEvent event) {
        try (Correlation ignored = Correlation.of(event.orderId())) {
            paymentService.refund(event.orderId());
        }
    }
}
