package com.foodordering.payment.domain;

import com.foodordering.contracts.events.OrderPlacedEvent;
import com.foodordering.contracts.events.PaymentFailedEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.payment.processing.CardPaymentCreator;
import com.foodordering.payment.processing.CashPaymentCreator;
import com.foodordering.payment.processing.PaymentCreatorRegistry;
import com.foodordering.payment.processing.WalletPaymentCreator;
import com.foodordering.payment.support.RecordingPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** PaymentService against H2 (no PostgreSQL) and a recording publisher (no broker). */
@DataJpaTest
@ActiveProfiles("test")
class PaymentServiceTest {

    @Autowired
    private PaymentRepository repository;

    private RecordingPublisher publisher;
    private PaymentService service;

    @BeforeEach
    void setUp() {
        publisher = new RecordingPublisher();
        service = new PaymentService(repository, new PaymentCreatorRegistry(
                List.of(new CardPaymentCreator(), new WalletPaymentCreator(), new CashPaymentCreator())), publisher);
    }

    private static OrderPlacedEvent placed(String orderId, String method, String amount, String token) {
        return new OrderPlacedEvent(orderId, "c1", new BigDecimal(amount), method, token, Instant.now());
    }

    @Test
    @Tag("FR-14")
    @DisplayName("FR-14: a successful charge is saved as SUCCEEDED and publishes payment.succeeded")
    void success() {
        service.process(placed("o1", "CARD", "20.00", "tok_ok"));

        assertThat(repository.findByOrderId("o1")).get()
                .extracting(Payment::getStatus).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.PAYMENT_SUCCEEDED);
    }

    @Test
    @Tag("FR-16")
    @DisplayName("FR-16: a declined charge is saved as FAILED and publishes payment.failed")
    void failure() {
        service.process(placed("o2", "WALLET", "150.00", null));

        assertThat(repository.findByOrderId("o2")).get()
                .extracting(Payment::getStatus).isEqualTo(PaymentStatus.FAILED);
        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.PAYMENT_FAILED);
        assertThat(((PaymentFailedEvent) publisher.published.get(0).event()).reason()).contains("Wallet");
    }

    @Test
    @Tag("FR-15")
    @DisplayName("FR-15: an unknown method fails the payment instead of crashing the consumer")
    void unknownMethodFails() {
        service.process(placed("o3", "BITCOIN", "20.00", null));

        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.PAYMENT_FAILED);
    }

    @Test
    @Tag("FR-18")
    @Tag("NFR-5")
    @DisplayName("FR-18/NFR-5: the same order.placed delivered twice charges the customer only once")
    void idempotentProcessing() {
        OrderPlacedEvent event = placed("o4", "CARD", "20.00", "tok_ok");

        Payment first = service.process(event);
        Payment second = service.process(event);

        assertThat(second.getPaymentId()).isEqualTo(first.getPaymentId());
        assertThat(repository.count()).isEqualTo(1);
        assertThat(publisher.count(RoutingKeys.PAYMENT_SUCCEEDED)).isEqualTo(1);
    }

    @Test
    @Tag("FR-17")
    @DisplayName("FR-17: refunding a paid order marks it REFUNDED and publishes payment.refunded")
    void refund() {
        service.process(placed("o5", "CARD", "20.00", "tok_ok"));

        service.refund("o5");

        Payment payment = repository.findByOrderId("o5").orElseThrow();
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(payment.getRefundedAt()).isNotNull();
        assertThat(publisher.routingKeys())
                .containsExactly(RoutingKeys.PAYMENT_SUCCEEDED, RoutingKeys.PAYMENT_REFUNDED);
    }

    @Test
    @Tag("FR-17")
    @Tag("NFR-5")
    @DisplayName("FR-17/NFR-5: a second refund message for the same order does nothing")
    void refundIsIdempotent() {
        service.process(placed("o6", "CASH_ON_PICKUP", "20.00", null));

        service.refund("o6");
        service.refund("o6");

        assertThat(publisher.count(RoutingKeys.PAYMENT_REFUNDED)).isEqualTo(1);
    }

    @Test
    @Tag("FR-17")
    @DisplayName("FR-17: a failed payment is never refunded, and an order with no payment is ignored")
    void noRefundForFailedOrMissing() {
        service.process(placed("o7", "CARD", "20.00", "tok_fail"));

        service.refund("o7");
        service.refund("unknown");

        assertThat(repository.findByOrderId("o7").orElseThrow().getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(publisher.count(RoutingKeys.PAYMENT_REFUNDED)).isZero();
    }
}
