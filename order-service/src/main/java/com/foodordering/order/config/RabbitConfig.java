package com.foodordering.order.config;

import com.foodordering.contracts.messaging.Messaging;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.autoconfigure.amqp.RabbitTemplateCustomizer;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares this service's part of the topology in Architecture_MessageTopology.puml:
 * the shared topic exchange, this service's durable queue and its bindings, and the
 * dead-letter exchange and queue. Declarations are idempotent, so every service can
 * declare the shared parts and start in any order (NFR-1, NFR-3).
 */
@Configuration
public class RabbitConfig {

    public static final String QUEUE = Messaging.Queues.ORDER;

    @Bean
    public TopicExchange foodEventsExchange() {
        return new TopicExchange(Messaging.EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(Messaging.DEAD_LETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(Messaging.DEAD_LETTER_QUEUE).build();
    }

    @Bean
    public Binding deadLetterBinding(Queue deadLetterQueue, DirectExchange deadLetterExchange) {
        // Dead-lettered messages keep their routing key unless one is set on the queue,
        // so each service queue routes its failures with its own queue name.
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with(QUEUE);
    }

    /** NFR-3: durable queue, so messages wait here while this service is down. */
    @Bean
    public Queue serviceQueue() {
        return QueueBuilder.durable(QUEUE)
                .deadLetterExchange(Messaging.DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(QUEUE)
                .build();
    }

    @Bean
    public Declarables serviceBindings(Queue serviceQueue, TopicExchange foodEventsExchange) {
        Queue queue = serviceQueue;
        TopicExchange exchange = foodEventsExchange;
        return new Declarables(
                BindingBuilder.bind(queue).to(exchange).with(RoutingKeys.PAYMENT_SUCCEEDED),
                BindingBuilder.bind(queue).to(exchange).with(RoutingKeys.PAYMENT_FAILED),
                BindingBuilder.bind(queue).to(exchange).with(RoutingKeys.PAYMENT_REFUNDED),
                BindingBuilder.bind(queue).to(exchange).with(RoutingKeys.KITCHEN_PREPARING),
                BindingBuilder.bind(queue).to(exchange).with(RoutingKeys.KITCHEN_READY),
                BindingBuilder.bind(queue).to(exchange).with(RoutingKeys.KITCHEN_REJECTED),
                BindingBuilder.bind(queue).to(exchange).with(RoutingKeys.KITCHEN_CANCEL_CONFIRMED),
                BindingBuilder.bind(queue).to(exchange).with(RoutingKeys.KITCHEN_CANCEL_REFUSED)
        );
    }

    /**
     * JSON message bodies (Technology table) for publishing. Only the template gets
     * the JSON converter: listeners take the raw Message and read it by routing key,
     * so no class names from message headers are ever trusted.
     */
    @Bean
    public RabbitTemplateCustomizer jsonRabbitTemplate(ObjectMapper objectMapper) {
        return template -> template.setMessageConverter(new Jackson2JsonMessageConverter(objectMapper));
    }
}
