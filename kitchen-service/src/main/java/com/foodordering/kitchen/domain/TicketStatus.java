package com.foodordering.kitchen.domain;

public enum TicketStatus {
    QUEUED,
    PREPARING,
    READY,
    REJECTED,
    CANCELLED;

    public boolean isActive() {
        return this == QUEUED || this == PREPARING;
    }
}
