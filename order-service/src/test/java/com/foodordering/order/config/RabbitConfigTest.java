package com.foodordering.order.config;

import com.foodordering.contracts.messaging.Messaging;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;

import static org.assertj.core.api.Assertions.assertThat;

/** Checks the declared topology without a broker (NFR-9). */
class RabbitConfigTest {

    private final RabbitConfig config = new RabbitConfig();

    @Test
    @Tag("NFR-3")
    @DisplayName("NFR-3: the Order Service queue is durable, so messages wait while the service is down")
    void queueIsDurable() {
        Queue queue = config.serviceQueue();
        assertThat(queue.getName()).isEqualTo(Messaging.Queues.ORDER);
        assertThat(queue.isDurable()).isTrue();
        assertThat(queue.isAutoDelete()).isFalse();
        assertThat(config.foodEventsExchange().isDurable()).isTrue();
    }

    @Test
    @Tag("FR-26")
    @DisplayName("FR-26: the Order Service queue dead-letters failed messages to food.dlx -> food.dead-letter")
    void deadLettering() {
        Queue queue = config.serviceQueue();
        assertThat(queue.getArguments())
                .containsEntry("x-dead-letter-exchange", Messaging.DEAD_LETTER_EXCHANGE)
                .containsEntry("x-dead-letter-routing-key", Messaging.Queues.ORDER);
        Queue dlq = config.deadLetterQueue();
        assertThat(dlq.getName()).isEqualTo(Messaging.DEAD_LETTER_QUEUE);
        assertThat(dlq.isDurable()).isTrue();
        Binding binding = config.deadLetterBinding(dlq, config.deadLetterExchange());
        assertThat(binding.getExchange()).isEqualTo(Messaging.DEAD_LETTER_EXCHANGE);
        assertThat(binding.getRoutingKey()).isEqualTo(Messaging.Queues.ORDER);
    }

    @Test
    @Tag("FR-24")
    @DisplayName("FR-24: the Order Service receives state changes only as events bound from food.events")
    void bindings() {
        var bindings = config.serviceBindings(config.serviceQueue(), config.foodEventsExchange())
                .getDeclarablesByType(Binding.class);
        assertThat(bindings).isNotEmpty().allSatisfy(b -> {
            assertThat(b.getExchange()).isEqualTo(Messaging.EXCHANGE);
            assertThat(b.getDestination()).isEqualTo(Messaging.Queues.ORDER);
        });
        // Exactly the routing keys in Architecture_MessageTopology.puml
        assertThat(bindings).extracting(Binding::getRoutingKey)
                .containsExactlyInAnyOrder("payment.succeeded", "payment.failed", "payment.refunded",
                        "kitchen.preparing", "kitchen.ready", "kitchen.rejected",
                        "kitchen.cancel_confirmed", "kitchen.cancel_refused");
    }
}
