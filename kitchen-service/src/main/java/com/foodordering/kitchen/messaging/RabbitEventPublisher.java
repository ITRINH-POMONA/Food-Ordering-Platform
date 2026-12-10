package com.foodordering.kitchen.messaging;

import com.foodordering.contracts.messaging.Messaging;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public RabbitEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publish(String routingKey, String orderId, Object event) {
        rabbitTemplate.convertAndSend(Messaging.EXCHANGE, routingKey, event, message -> {
            message.getMessageProperties().setCorrelationId(orderId);
            message.getMessageProperties().setHeader(Messaging.CORRELATION_HEADER, orderId);
            return message;
        });
        log.info("Published {}", routingKey);
    }
}
