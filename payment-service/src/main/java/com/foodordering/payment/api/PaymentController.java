package com.foodordering.payment.api;

import com.foodordering.payment.domain.Payment;
import com.foodordering.payment.domain.PaymentRepository;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentRepository repository;

    public PaymentController(PaymentRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/order/{orderId}")
    @Operation(summary = "Read the payment status for an order (read only)")
    public ResponseEntity<?> getPaymentForOrder(@PathVariable String orderId) {
        return repository.findByOrderId(orderId)
                .<ResponseEntity<?>>map(p -> ResponseEntity.ok(PaymentResponse.from(p)))
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("reason", "No payment for order " + orderId)));
    }

    public record PaymentResponse(String paymentId, String orderId, BigDecimal amount, String method,
                                  String status, String reason, Instant createdAt, Instant refundedAt) {
        static PaymentResponse from(Payment p) {
            return new PaymentResponse(p.getPaymentId(), p.getOrderId(), p.getAmount(), p.getMethod(),
                    p.getStatus().name(), p.getReason(), p.getCreatedAt(), p.getRefundedAt());
        }
    }
}
