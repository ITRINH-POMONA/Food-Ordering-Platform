package com.foodordering.kitchen.command;

import com.foodordering.contracts.events.KitchenEvent;
import com.foodordering.kitchen.domain.Ticket;
import com.foodordering.kitchen.domain.TicketNotFoundException;
import com.foodordering.kitchen.domain.TicketRepository;
import com.foodordering.kitchen.logging.Correlation;
import com.foodordering.kitchen.messaging.EventPublisher;

import java.time.Instant;

/** Loads the ticket, applies one change, saves it and publishes the change (FR-23). */
abstract class AbstractTicketCommand implements TicketCommand {

    protected final String ticketId;
    private final TicketRepository repository;
    private final EventPublisher publisher;

    AbstractTicketCommand(String ticketId, TicketRepository repository, EventPublisher publisher) {
        this.ticketId = ticketId;
        this.repository = repository;
        this.publisher = publisher;
    }

    @Override
    public Ticket execute() {
        Ticket ticket = repository.findById(ticketId).orElseThrow(() -> new TicketNotFoundException(ticketId));
        try (Correlation ignored = Correlation.of(ticket.getOrderId())) {
            apply(ticket);
            Ticket saved = repository.save(ticket);
            publisher.publish(routingKey(), saved.getOrderId(), new KitchenEvent(saved.getOrderId(),
                    saved.getTicketId(), saved.getStatus().name(), saved.getRejectionReason(), Instant.now()));
            return saved;
        }
    }

    protected abstract void apply(Ticket ticket);

    protected abstract String routingKey();
}
