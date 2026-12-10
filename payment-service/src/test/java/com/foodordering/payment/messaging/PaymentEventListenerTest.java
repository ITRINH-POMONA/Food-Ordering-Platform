package com.foodordering.payment.messaging;

import com.foodordering.payment.config.RabbitConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.foodordering.contracts.events.KitchenEvent;
import com.foodordering.contracts.events.OrderPlacedEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.payment.domain.PaymentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class PaymentEventListenerTest {

    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final PaymentService service = mock(PaymentService.class);
    private final PaymentEventListener listener = new PaymentEventListener(service, mapper);

    private Message message(String key, Object body) throws Exception {
        MessageProperties props = new MessageProperties();
        props.setReceivedRoutingKey(key);
        props.setCorrelationId("o1");
        return new Message(mapper.writeValueAsBytes(body), props);
    }

    @Test
    @Tag("FR-14")
    @DisplayName("FR-14: order.placed is processed as a payment")
    void orderPlaced() throws Exception {
        listener.receive(message(RoutingKeys.ORDER_PLACED,
                new OrderPlacedEvent("o1", "c", BigDecimal.TEN, "CARD", "tok", Instant.now())));
        verify(service).process(any());
    }

    @Test
    @Tag("FR-17")
    @Tag("FR-21")
    @DisplayName("FR-17/FR-21: kitchen.rejected and kitchen.cancel_confirmed both trigger a refund")
    void refundsOnKitchenEvents() throws Exception {
        KitchenEvent event = new KitchenEvent("o1", "t1", "REJECTED", "full", Instant.now());
        listener.receive(message(RoutingKeys.KITCHEN_REJECTED, event));
        listener.receive(message(RoutingKeys.KITCHEN_CANCEL_CONFIRMED, event));
        verify(service, times(2)).refund("o1");
    }

    @Test
    @Tag("FR-24")
    @DisplayName("FR-24: the Payment Service handles exactly the routing keys its queue is bound to")
    void handlesEveryBoundRoutingKey() {
        assertThat(listener.routingKeys()).containsExactlyInAnyOrderElementsOf(RabbitConfig.SUBSCRIBED_KEYS);
    }
}
