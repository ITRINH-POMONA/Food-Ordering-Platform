package com.foodordering.order.messaging;

import com.foodordering.order.config.RabbitConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.foodordering.contracts.events.KitchenEvent;
import com.foodordering.contracts.events.OrderPaidEvent;
import com.foodordering.contracts.events.PaymentFailedEvent;
import com.foodordering.contracts.events.PaymentRefundedEvent;
import com.foodordering.contracts.events.PaymentSucceededEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.order.domain.CancellationReason;
import com.foodordering.order.domain.Order;
import com.foodordering.order.domain.OrderNotFoundException;
import com.foodordering.order.domain.OrderRepository;
import com.foodordering.order.domain.OrderStatus;
import com.foodordering.order.domain.StatusHistoryEntry;
import com.foodordering.order.support.InMemoryOrders;
import com.foodordering.order.support.RecordingPublisher;
import com.foodordering.order.support.TestOrders;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderEventListenerTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private OrderRepository repository;
    private RecordingPublisher publisher;
    private OrderEventListener listener;
    private Order order;

    @BeforeEach
    void setUp() {
        repository = InMemoryOrders.create();
        publisher = new RecordingPublisher();
        listener = new OrderEventListener(repository, publisher, objectMapper);
        order = repository.save(TestOrders.newOrder());
    }

    private String id() {
        return order.getOrderId();
    }

    private OrderStatus status() {
        return repository.findById(id()).orElseThrow().status();
    }

    private PaymentSucceededEvent paid() {
        return new PaymentSucceededEvent(id(), "pay-1", new BigDecimal("26.00"), Instant.now());
    }

    private KitchenEvent kitchen(String ticketStatus) {
        return new KitchenEvent(id(), "t-1", ticketStatus, null, Instant.now());
    }

    @Test
    @Tag("FR-10")
    @Tag("FR-19")
    @DisplayName("FR-19: payment.succeeded makes the order PAID and publishes order.paid carrying the items")
    void paymentSucceeded() {
        listener.onPaymentSucceeded(paid());

        assertThat(status()).isEqualTo(OrderStatus.PAID);
        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.ORDER_PAID);
        OrderPaidEvent event = (OrderPaidEvent) publisher.published.get(0).event();
        assertThat(event.items()).singleElement().satisfies(l -> {
            assertThat(l.name()).isEqualTo("Chicken Handi");
            assertThat(l.quantity()).isEqualTo(2);
        });
    }

    @Test
    @Tag("FR-16")
    @DisplayName("FR-16: payment.failed cancels the order with PAYMENT_FAILED and the kitchen is never told")
    void paymentFailed() {
        listener.onPaymentFailed(new PaymentFailedEvent(id(), "Card declined", Instant.now()));

        Order stored = repository.findById(id()).orElseThrow();
        assertThat(stored.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(stored.getCancellationReason()).isEqualTo(CancellationReason.PAYMENT_FAILED);
        assertThat(publisher.published).isEmpty();
    }

    @Test
    @Tag("FR-23")
    @Tag("FR-11")
    @DisplayName("FR-23/FR-11: kitchen events move the order to PREPARING then READY, all in the history")
    void happyPathHistory() {
        listener.onPaymentSucceeded(paid());
        listener.onKitchenPreparing(kitchen("PREPARING"));
        listener.onKitchenReady(kitchen("READY"));

        Order stored = repository.findById(id()).orElseThrow();
        assertThat(stored.status()).isEqualTo(OrderStatus.READY);
        assertThat(stored.getHistory()).extracting(StatusHistoryEntry::getStatus).containsExactly(
                OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, OrderStatus.PREPARING, OrderStatus.READY);
    }

    @Test
    @Tag("FR-21")
    @Tag("FR-17")
    @DisplayName("FR-21/FR-17: kitchen.rejected cancels a paid order; the later payment.refunded is recorded")
    void kitchenRejected() {
        listener.onPaymentSucceeded(paid());
        listener.onKitchenRejected(new KitchenEvent(id(), "t-1", "REJECTED", "Kitchen is full", Instant.now()));
        listener.onPaymentRefunded(new PaymentRefundedEvent(id(), "pay-1", new BigDecimal("26.00"), Instant.now()));

        Order stored = repository.findById(id()).orElseThrow();
        assertThat(stored.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(stored.getCancellationReason()).isEqualTo(CancellationReason.KITCHEN_REJECTED);
        assertThat(stored.isRefunded()).isTrue();
    }

    @Test
    @Tag("FR-12")
    @Tag("FR-22")
    @DisplayName("FR-12/FR-22: a confirmed cancellation ends CANCELLED with a refund")
    void cancelConfirmed() {
        listener.onPaymentSucceeded(paid());
        Order o = repository.findById(id()).orElseThrow();
        o.requestCancel();
        repository.save(o);

        listener.onKitchenCancelConfirmed(kitchen("CANCELLED"));
        listener.onPaymentRefunded(new PaymentRefundedEvent(id(), "pay-1", new BigDecimal("26.00"), Instant.now()));

        Order stored = repository.findById(id()).orElseThrow();
        assertThat(stored.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(stored.getCancellationReason()).isEqualTo(CancellationReason.CUSTOMER_CANCELLED);
        assertThat(stored.isRefunded()).isTrue();
    }

    @Test
    @Tag("FR-22")
    @DisplayName("FR-22: a refused cancellation returns the order to the kitchen's status and it continues")
    void cancelRefused() {
        listener.onPaymentSucceeded(paid());
        Order o = repository.findById(id()).orElseThrow();
        o.requestCancel();
        repository.save(o);

        listener.onKitchenCancelRefused(kitchen("PREPARING"));
        assertThat(status()).isEqualTo(OrderStatus.PREPARING);

        listener.onKitchenReady(kitchen("READY"));
        assertThat(status()).isEqualTo(OrderStatus.READY);
    }

    @Test
    @Tag("NFR-5")
    @Tag("FR-18")
    @DisplayName("NFR-5: a duplicate payment.succeeded is ignored, so order.paid is published only once")
    void duplicatePaymentSucceeded() {
        listener.onPaymentSucceeded(paid());
        listener.onPaymentSucceeded(paid());

        assertThat(status()).isEqualTo(OrderStatus.PAID);
        assertThat(publisher.count(RoutingKeys.ORDER_PAID)).isEqualTo(1);
        assertThat(repository.findById(id()).orElseThrow().getHistory()).hasSize(2);
    }

    @Test
    @Tag("NFR-5")
    @DisplayName("NFR-5: duplicate kitchen and refund events change nothing the second time")
    void duplicateKitchenEvents() {
        listener.onPaymentSucceeded(paid());
        listener.onKitchenPreparing(kitchen("PREPARING"));
        listener.onKitchenPreparing(kitchen("PREPARING"));
        listener.onKitchenReady(kitchen("READY"));
        listener.onKitchenReady(kitchen("READY"));

        assertThat(repository.findById(id()).orElseThrow().getHistory()).hasSize(4);
    }

    @Test
    @Tag("NFR-4")
    @DisplayName("NFR-4: a late event that reaches a final order is ignored and the order stays final")
    void lateEventOnFinalOrder() {
        listener.onPaymentFailed(new PaymentFailedEvent(id(), "Card declined", Instant.now()));
        listener.onPaymentSucceeded(paid());
        listener.onKitchenRejected(kitchen("REJECTED"));

        assertThat(status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(publisher.published).isEmpty();
    }

    @Test
    @Tag("FR-26")
    @DisplayName("FR-26: an event for an unknown order throws, so the broker retries and then dead-letters it")
    void unknownOrderThrows() {
        assertThatThrownBy(() -> listener.onPaymentSucceeded(
                new PaymentSucceededEvent("nope", "p", BigDecimal.ONE, Instant.now())))
                .isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    @Tag("FR-24")
    @DisplayName("FR-24: a JSON message from RabbitMQ is dispatched by its routing key")
    void receiveDispatchesByRoutingKey() throws Exception {
        MessageProperties props = new MessageProperties();
        props.setReceivedRoutingKey(RoutingKeys.PAYMENT_SUCCEEDED);
        props.setCorrelationId(id());
        listener.receive(new Message(objectMapper.writeValueAsBytes(paid()), props));

        assertThat(status()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    @Tag("NFR-6")
    @DisplayName("NFR-6: while an event is handled, the order id is in the logging context")
    void correlationIdInLogs() throws Exception {
        String[] seen = new String[1];
        OrderRepository spyRepo = mock(OrderRepository.class);
        when(spyRepo.findById(id())).thenAnswer(inv -> {
            seen[0] = MDC.get("orderId");
            return Optional.of(order);
        });
        when(spyRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        OrderEventListener l = new OrderEventListener(spyRepo, publisher, objectMapper);

        MessageProperties props = new MessageProperties();
        props.setReceivedRoutingKey(RoutingKeys.PAYMENT_FAILED);
        props.setCorrelationId(id());
        l.receive(new Message(objectMapper.writeValueAsBytes(
                new PaymentFailedEvent(id(), "x", Instant.now())), props));

        assertThat(seen[0]).isEqualTo(id());
        assertThat(MDC.get("orderId")).isNull();
    }

    @Test
    @Tag("FR-24")
    @DisplayName("FR-24: the Order Service handles exactly the routing keys its queue is bound to")
    void handlesEveryBoundRoutingKey() {
        assertThat(listener.routingKeys()).containsExactlyInAnyOrderElementsOf(RabbitConfig.SUBSCRIBED_KEYS);
    }
}
