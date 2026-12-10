package com.foodordering.kitchen.domain;

import com.foodordering.contracts.events.KitchenEvent;
import com.foodordering.contracts.events.OrderPaidEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.kitchen.command.TicketCommand;
import com.foodordering.kitchen.messaging.EventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class KitchenService {

    private static final Logger log = LoggerFactory.getLogger(KitchenService.class);

    private final TicketRepository tickets;
    private final UnavailableItemRepository unavailableItems;
    private final EventPublisher publisher;
    private final int ticketLimit;

    public KitchenService(TicketRepository tickets, UnavailableItemRepository unavailableItems,
                          EventPublisher publisher, @Value("${kitchen.ticket-limit:10}") int ticketLimit) {
        this.tickets = tickets;
        this.unavailableItems = unavailableItems;
        this.publisher = publisher;
        this.ticketLimit = ticketLimit;
    }

    /**
     * FR-19: creates a ticket for a paid order. FR-21: if an item is unavailable or the
     * kitchen is at its limit of active tickets, the ticket is stored as REJECTED and
     * kitchen.rejected is published instead. A duplicate order.paid is ignored (NFR-5).
     */
    @Transactional
    public Ticket createTicket(OrderPaidEvent event) {
        Optional<Ticket> existing = tickets.findByOrderId(event.orderId());
        if (existing.isPresent()) {
            log.info("Duplicate order.paid ignored; ticket is {}", existing.get().getStatus());
            return existing.get();
        }
        Ticket ticket = new Ticket(event.orderId(), ticketItems(event));
        Optional<String> rejection = rejectionReason(event);
        rejection.ifPresent(ticket::reject);
        tickets.save(ticket);

        if (rejection.isPresent()) {
            log.info("Order rejected: {}", rejection.get());
            publish(RoutingKeys.KITCHEN_REJECTED, ticket);
        } else {
            log.info("Ticket {} queued", ticket.getTicketId());
        }
        return ticket;
    }

    private static List<TicketItem> ticketItems(OrderPaidEvent event) {
        return event.items().stream()
                .map(l -> new TicketItem(l.menuItemId(), l.name(), l.quantity()))
                .toList();
    }

    private Optional<String> rejectionReason(OrderPaidEvent event) {
        Optional<String> unavailable = event.items().stream()
                .filter(line -> unavailableItems.existsById(line.menuItemId()))
                .findFirst()
                .map(line -> "Item '" + line.name() + "' is unavailable");
        if (unavailable.isPresent()) {
            return unavailable;
        }
        if (tickets.countActive() >= ticketLimit) {
            return Optional.of("Kitchen is at its limit of " + ticketLimit + " active tickets");
        }
        return Optional.empty();
    }

    /**
     * FR-22: confirm the cancellation if preparation has not started, refuse it if it has.
     * A ticket that was already rejected or cancelled needs nothing more.
     */
    @Transactional
    public void handleCancelRequest(String orderId) {
        Optional<Ticket> found = tickets.findByOrderId(orderId);
        if (found.isEmpty()) {
            log.warn("Cancel request for an order with no ticket; ignored");
            return;
        }
        Ticket ticket = found.get();
        switch (ticket.getStatus()) {
            case QUEUED -> {
                ticket.cancel();
                tickets.save(ticket);
                log.info("Cancellation confirmed");
                publish(RoutingKeys.KITCHEN_CANCEL_CONFIRMED, ticket);
            }
            case PREPARING, READY -> {
                log.info("Cancellation refused; ticket is {}", ticket.getStatus());
                publish(RoutingKeys.KITCHEN_CANCEL_REFUSED, ticket);
            }
            case REJECTED, CANCELLED -> log.info("Cancel request ignored; ticket is already {}", ticket.getStatus());
        }
    }

    /** Runs a staff command in one transaction (Command pattern). */
    @Transactional
    public Ticket execute(TicketCommand command) {
        Ticket ticket = command.execute();
        log.info("{} ran; ticket {} is {}",
                command.getClass().getSimpleName(), ticket.getTicketId(), ticket.getStatus());
        return ticket;
    }

    @Transactional(readOnly = true)
    public List<Ticket> listTickets(TicketStatus status) {
        List<TicketStatus> statuses = status == null
                ? List.of(TicketStatus.QUEUED, TicketStatus.PREPARING)
                : List.of(status);
        return tickets.findByStatusInOrderByCreatedAt(statuses);
    }

    public int getTicketLimit() {
        return ticketLimit;
    }

    private void publish(String routingKey, Ticket ticket) {
        publisher.publish(routingKey, ticket.getOrderId(), new KitchenEvent(ticket.getOrderId(),
                ticket.getTicketId(), ticket.getStatus().name(), ticket.getRejectionReason(), Instant.now()));
    }
}
