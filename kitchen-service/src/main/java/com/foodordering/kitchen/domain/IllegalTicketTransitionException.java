package com.foodordering.kitchen.domain;

public class IllegalTicketTransitionException extends RuntimeException {

    public IllegalTicketTransitionException(TicketStatus from, String change) {
        super("Ticket in status " + from + " can not " + change);
    }
}
