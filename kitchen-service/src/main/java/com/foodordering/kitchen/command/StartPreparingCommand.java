package com.foodordering.kitchen.command;

import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.kitchen.domain.Ticket;
import com.foodordering.kitchen.domain.TicketRepository;
import com.foodordering.kitchen.messaging.EventPublisher;

/** QUEUED -> PREPARING, publishes kitchen.preparing (FR-20). */
public class StartPreparingCommand extends AbstractTicketCommand {

    public StartPreparingCommand(String ticketId, TicketRepository repository, EventPublisher publisher) {
        super(ticketId, repository, publisher);
    }

    @Override
    protected void apply(Ticket ticket) {
        ticket.start();
    }

    @Override
    protected String routingKey() {
        return RoutingKeys.KITCHEN_PREPARING;
    }
}
