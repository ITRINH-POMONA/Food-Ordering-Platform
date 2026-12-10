package com.foodordering.kitchen.domain;

public class TicketNotFoundException extends RuntimeException {

    public TicketNotFoundException(String ticketId) {
        super("Ticket " + ticketId + " does not exist");
    }
}
