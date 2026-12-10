package com.foodordering.order.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * An order and its lifecycle. The current status is stored; the matching
 * {@link OrderState} object decides which changes are allowed (State pattern).
 */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    private String orderId;

    @Column(nullable = false)
    private String customerId;

    private String customerName;

    @Column(nullable = false)
    private String paymentMethod;

    private String promoCode;

    @Column(precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(precision = 10, scale = 2)
    private BigDecimal discount;

    @Column(precision = 10, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    private String cancellationReason;

    private boolean refunded;

    private Instant createdAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "order_items", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "position")
    private List<OrderItem> items = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "order_status_history", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "position")
    private List<StatusHistoryEntry> history = new ArrayList<>();

    @Transient
    private Clock clock = Clock.systemUTC();

    protected Order() {
        // for JPA
    }

    /** Creates a new order in PENDING_PAYMENT (FR-10). */
    public Order(String customerId, String customerName, String paymentMethod, String promoCode,
                 List<OrderItem> items, BigDecimal subtotal, BigDecimal discount) {
        this.orderId = UUID.randomUUID().toString();
        this.customerId = customerId;
        this.customerName = customerName;
        this.paymentMethod = paymentMethod;
        this.promoCode = promoCode;
        this.items = new ArrayList<>(items);
        this.subtotal = subtotal;
        this.discount = discount;
        this.total = subtotal.subtract(discount);
        this.status = OrderStatus.PENDING_PAYMENT;
        this.createdAt = clock.instant();
        this.history.add(new StatusHistoryEntry(status, createdAt, "Order placed"));
    }

    // ----- lifecycle: each call is delegated to the current state -----

    public OrderStatus status() {
        return status;
    }

    OrderState state() {
        return OrderState.of(status);
    }

    public void onPaymentSucceeded() {
        state().onPaymentSucceeded(this);
    }

    public void onPaymentFailed() {
        state().onPaymentFailed(this);
    }

    public void onKitchenPreparing() {
        state().onKitchenPreparing(this);
    }

    public void onKitchenReady() {
        state().onKitchenReady(this);
    }

    public void onKitchenRejected() {
        state().onKitchenRejected(this);
    }

    public void requestCancel() {
        state().requestCancel(this);
    }

    public void onCancelConfirmed() {
        state().onCancelConfirmed(this);
    }

    public void onCancelRefused(OrderStatus kitchenStatus) {
        state().onCancelRefused(this, kitchenStatus);
    }

    /**
     * Records a refund in the status history (FR-12, FR-17). A second refund
     * message for the same order is ignored (NFR-5).
     *
     * @return true if the refund was recorded now, false if it was already recorded
     */
    public boolean recordRefund() {
        if (refunded) {
            return false;
        }
        refunded = true;
        history.add(new StatusHistoryEntry(status, clock.instant(), "Payment refunded"));
        return true;
    }

    void changeState(OrderState next, String note) {
        this.status = next.status();
        history.add(new StatusHistoryEntry(status, clock.instant(), note));
    }

    void cancel(String reason, String note) {
        this.cancellationReason = reason;
        changeState(CancelledState.INSTANCE, note + " (" + reason + ")");
    }

    public boolean isFinal() {
        return status == OrderStatus.READY || status == OrderStatus.CANCELLED;
    }

    // ----- getters -----

    public String getOrderId() {
        return orderId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getPromoCode() {
        return promoCode;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public boolean isRefunded() {
        return refunded;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<StatusHistoryEntry> getHistory() {
        return Collections.unmodifiableList(history);
    }
}
