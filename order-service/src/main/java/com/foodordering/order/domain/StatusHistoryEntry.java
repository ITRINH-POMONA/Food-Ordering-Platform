package com.foodordering.order.domain;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;

/** FR-11: one step in an order's status history. */
@Embeddable
public class StatusHistoryEntry {

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private Instant timestamp;

    private String note;

    protected StatusHistoryEntry() {
        // for JPA
    }

    public StatusHistoryEntry(OrderStatus status, Instant timestamp, String note) {
        this.status = status;
        this.timestamp = timestamp;
        this.note = note;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getNote() {
        return note;
    }
}
