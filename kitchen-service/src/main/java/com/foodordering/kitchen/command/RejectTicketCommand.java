package com.foodordering.kitchen.command;

import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.kitchen.domain.Ticket;
import com.foodordering.kitchen.domain.TicketRepository;
import com.foodordering.kitchen.messaging.EventPublisher;

/** QUEUED -> REJECTED, publishes kitchen.rejected so the order is cancelled and refunded (FR-21). */
public class RejectTicketCommand extends AbstractTicketCommand {

    private final String reason;

    public RejectTicketCommand(String ticketId, String reason, TicketRepository repository, EventPublisher publisher) {
        super(ticketId, repository, publisher);
        this.reason = (reason == null || reason.isBlank()) ? "Rejected by kitchen staff" : reason;
    }

    @Override
    protected void apply(Ticket ticket) {
        ticket.reject(reason);
    }

    @Override
    protected String routingKey() {
        return RoutingKeys.KITCHEN_REJECTED;
    }
}
