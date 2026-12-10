package com.foodordering.payment.domain;

import com.foodordering.contracts.events.OrderPlacedEvent;
import com.foodordering.contracts.events.PaymentFailedEvent;
import com.foodordering.contracts.events.PaymentRefundedEvent;
import com.foodordering.contracts.events.PaymentSucceededEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.payment.messaging.EventPublisher;
import com.foodordering.payment.processing.PaymentCreator;
import com.foodordering.payment.processing.PaymentCreatorRegistry;
import com.foodordering.payment.processing.PaymentRequest;
import com.foodordering.payment.processing.PaymentResult;
import com.foodordering.payment.processing.UnsupportedPaymentMethodException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository repository;
    private final PaymentCreatorRegistry registry;
    private final EventPublisher publisher;

    public PaymentService(PaymentRepository repository, PaymentCreatorRegistry registry, EventPublisher publisher) {
        this.repository = repository;
        this.registry = registry;
        this.publisher = publisher;
    }

    /**
     * FR-14: charges a placed order with its method. Idempotent (FR-18, NFR-5): if this
     * order already has a payment, the duplicate message is ignored and nothing is charged.
     */
    @Transactional
    public Payment process(OrderPlacedEvent event) {
        Optional<Payment> existing = repository.findByOrderId(event.orderId());
        if (existing.isPresent()) {
            log.info("Duplicate order.placed ignored; payment already {}", existing.get().getStatus());
            return existing.get();
        }

        PaymentResult result = charge(event);
        Payment payment = repository.save(new Payment(event.orderId(), event.amount(), event.paymentMethod(),
                result.success() ? PaymentStatus.SUCCEEDED : PaymentStatus.FAILED, result.reason()));
        publishOutcome(event, payment, result);
        return payment;
    }

    /** Strategy and Factory Method: the creator for the method charges it; an unknown method is a decline. */
    private PaymentResult charge(OrderPlacedEvent event) {
        try {
            PaymentCreator creator = registry.creatorFor(event.paymentMethod());
            return creator.charge(new PaymentRequest(event.orderId(), event.amount(),
                    event.paymentMethod(), event.cardToken()));
        } catch (UnsupportedPaymentMethodException e) {
            return PaymentResult.declined(e.getMessage());
        }
    }

    private void publishOutcome(OrderPlacedEvent event, Payment payment, PaymentResult result) {
        if (result.success()) {
            log.info("Payment of {} by {} succeeded", event.amount(), event.paymentMethod());
            publisher.publish(RoutingKeys.PAYMENT_SUCCEEDED, event.orderId(), new PaymentSucceededEvent(
                    event.orderId(), payment.getPaymentId(), payment.getAmount(), Instant.now()));
        } else {
            log.info("Payment by {} failed: {}", event.paymentMethod(), result.reason());
            publisher.publish(RoutingKeys.PAYMENT_FAILED, event.orderId(),
                    new PaymentFailedEvent(event.orderId(), result.reason(), Instant.now()));
        }
    }

    /**
     * FR-17: refunds a paid order after a kitchen rejection or a confirmed cancellation.
     * Only a SUCCEEDED payment is refunded, so a duplicate message does nothing (NFR-5).
     */
    @Transactional
    public Optional<Payment> refund(String orderId) {
        Optional<Payment> found = repository.findByOrderId(orderId);
        if (found.isEmpty()) {
            log.warn("No payment to refund");
            return Optional.empty();
        }
        Payment payment = found.get();
        if (payment.getStatus() != PaymentStatus.SUCCEEDED) {
            log.info("Refund skipped; payment is {}", payment.getStatus());
            return found;
        }
        PaymentResult result = registry.creatorFor(payment.getMethod()).refund(payment);
        if (!result.success()) {
            throw new IllegalStateException("Refund failed: " + result.reason());
        }
        payment.markRefunded();
        repository.save(payment);
        log.info("Refunded {}", payment.getAmount());
        publisher.publish(RoutingKeys.PAYMENT_REFUNDED, orderId, new PaymentRefundedEvent(
                orderId, payment.getPaymentId(), payment.getAmount(), Instant.now()));
        return found;
    }
}
