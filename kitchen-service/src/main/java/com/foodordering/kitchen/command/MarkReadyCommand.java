package com.foodordering.kitchen.command;

import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.kitchen.domain.Ticket;
import com.foodordering.kitchen.domain.TicketRepository;
import com.foodordering.kitchen.messaging.EventPublisher;

/** PREPARING -> READY, publishes kitchen.ready (FR-20). */
public class MarkReadyCommand extends AbstractTicketCommand {

    public MarkReadyCommand(String ticketId, TicketRepository repository, EventPublisher publisher) {
        super(ticketId, repository, publisher);
    }

    @Override
    protected void apply(Ticket ticket) {
        ticket.markReady();
    }

    @Override
    protected String routingKey() {
        return RoutingKeys.KITCHEN_READY;
    }
}
