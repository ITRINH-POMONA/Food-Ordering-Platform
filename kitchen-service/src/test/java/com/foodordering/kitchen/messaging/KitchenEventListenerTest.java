package com.foodordering.kitchen.messaging;

import com.foodordering.kitchen.config.RabbitConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.foodordering.contracts.events.OrderCancelRequestedEvent;
import com.foodordering.contracts.events.OrderLine;
import com.foodordering.contracts.events.OrderPaidEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.kitchen.domain.KitchenService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class KitchenEventListenerTest {

    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final KitchenService service = mock(KitchenService.class);
    private final KitchenEventListener listener = new KitchenEventListener(service, mapper);

    private Message message(String key, Object body) throws Exception {
        MessageProperties props = new MessageProperties();
        props.setReceivedRoutingKey(key);
        props.setCorrelationId("o1");
        return new Message(mapper.writeValueAsBytes(body), props);
    }

    @Test
    @Tag("FR-19")
    @DisplayName("FR-19: order.paid creates a ticket")
    void orderPaid() throws Exception {
        listener.receive(message(RoutingKeys.ORDER_PAID, new OrderPaidEvent("o1", "c",
                List.of(new OrderLine("m1", "Pie", BigDecimal.TEN, 1)), Instant.now())));
        verify(service).createTicket(any());
    }

    @Test
    @Tag("FR-22")
    @DisplayName("FR-22: order.cancel_requested is handled as a cancel request")
    void cancelRequested() throws Exception {
        listener.receive(message(RoutingKeys.ORDER_CANCEL_REQUESTED,
                new OrderCancelRequestedEvent("o1", Instant.now())));
        verify(service).handleCancelRequest("o1");
    }

    @Test
    @Tag("FR-24")
    @DisplayName("FR-24: the Kitchen Service handles exactly the routing keys its queue is bound to")
    void handlesEveryBoundRoutingKey() {
        assertThat(listener.routingKeys()).containsExactlyInAnyOrderElementsOf(RabbitConfig.SUBSCRIBED_KEYS);
    }
}
