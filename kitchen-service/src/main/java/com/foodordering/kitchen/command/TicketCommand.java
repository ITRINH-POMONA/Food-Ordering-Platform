package com.foodordering.kitchen.command;

import com.foodordering.kitchen.domain.Ticket;

/** Command pattern: one staff action on a ticket. REST calls become commands, so each action has one code path. */
public interface TicketCommand {

    Ticket execute();
}
