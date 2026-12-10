package com.foodordering.kitchen.domain;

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

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** A kitchen ticket for one paid order. orderId is unique, so a paid order gets one ticket (NFR-5). */
@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    private String ticketId;

    @Column(nullable = false, unique = true)
    private String orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status;

    private String rejectionReason;

    private Instant createdAt;

    private Instant updatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "ticket_items", joinColumns = @JoinColumn(name = "ticket_id"))
    @OrderColumn(name = "position")
    private List<TicketItem> items = new ArrayList<>();

    protected Ticket() {
        // for JPA
    }

    public Ticket(String orderId, List<TicketItem> items) {
        this.ticketId = UUID.randomUUID().toString();
        this.orderId = orderId;
        this.items = new ArrayList<>(items);
        this.status = TicketStatus.QUEUED;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    /** QUEUED -> PREPARING */
    public void start() {
        require(TicketStatus.QUEUED, "start preparing");
        moveTo(TicketStatus.PREPARING);
    }

    /** PREPARING -> READY */
    public void markReady() {
        require(TicketStatus.PREPARING, "be marked ready");
        moveTo(TicketStatus.READY);
    }

    /** QUEUED -> REJECTED: the kitchen can not make this order (FR-21). */
    public void reject(String reason) {
        require(TicketStatus.QUEUED, "be rejected");
        this.rejectionReason = reason;
        moveTo(TicketStatus.REJECTED);
    }

    /** QUEUED -> CANCELLED: the customer cancelled before preparation started (FR-22). */
    public void cancel() {
        require(TicketStatus.QUEUED, "be cancelled");
        moveTo(TicketStatus.CANCELLED);
    }

    private void require(TicketStatus expected, String change) {
        if (status != expected) {
            throw new IllegalTicketTransitionException(status, change);
        }
    }

    private void moveTo(TicketStatus next) {
        this.status = next;
        this.updatedAt = Instant.now();
    }

    public String getTicketId() {
        return ticketId;
    }

    public String getOrderId() {
        return orderId;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<TicketItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
