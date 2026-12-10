package com.foodordering.kitchen.domain;

import com.foodordering.contracts.events.KitchenEvent;
import com.foodordering.contracts.events.OrderLine;
import com.foodordering.contracts.events.OrderPaidEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.kitchen.command.MarkReadyCommand;
import com.foodordering.kitchen.command.StartPreparingCommand;
import com.foodordering.kitchen.support.RecordingPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** KitchenService against H2 and a recording publisher (NFR-9). Ticket limit is 2 here. */
@DataJpaTest
@ActiveProfiles("test")
class KitchenServiceTest {

    @Autowired
    private TicketRepository tickets;

    @Autowired
    private UnavailableItemRepository unavailable;

    private RecordingPublisher publisher;
    private KitchenService service;

    @BeforeEach
    void setUp() {
        publisher = new RecordingPublisher();
        service = new KitchenService(tickets, unavailable, publisher, 2);
    }

    private static OrderPaidEvent paid(String orderId, String... menuItemIds) {
        List<OrderLine> lines = java.util.Arrays.stream(menuItemIds)
                .map(id -> new OrderLine(id, "Item " + id, new BigDecimal("10.00"), 1)).toList();
        return new OrderPaidEvent(orderId, "c1", lines, Instant.now());
    }

    @Test
    @Tag("FR-19")
    @DisplayName("FR-19: a paid order gets a QUEUED ticket with its items")
    void createsTicket() {
        Ticket t = service.createTicket(paid("o1", "m1", "m2"));

        assertThat(t.getStatus()).isEqualTo(TicketStatus.QUEUED);
        assertThat(tickets.findByOrderId("o1")).get().satisfies(s -> assertThat(s.getItems()).hasSize(2));
        assertThat(publisher.published).isEmpty();
    }

    @Test
    @Tag("FR-19")
    @Tag("NFR-5")
    @DisplayName("NFR-5: a duplicate order.paid creates no second ticket")
    void duplicateOrderPaid() {
        service.createTicket(paid("o1", "m1"));
        service.createTicket(paid("o1", "m1"));

        assertThat(tickets.count()).isEqualTo(1);
    }

    @Test
    @Tag("FR-21")
    @DisplayName("FR-21: an order with an item the kitchen marked unavailable is rejected")
    void rejectsUnavailableItem() {
        unavailable.save(new UnavailableItem("m2"));

        Ticket t = service.createTicket(paid("o1", "m1", "m2"));

        assertThat(t.getStatus()).isEqualTo(TicketStatus.REJECTED);
        assertThat(t.getRejectionReason()).contains("Item m2");
        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.KITCHEN_REJECTED);
    }

    @Test
    @Tag("FR-21")
    @DisplayName("FR-21: when active tickets are at the limit, the next paid order is rejected")
    void rejectsAtLimit() {
        service.createTicket(paid("o1", "m1"));
        service.createTicket(paid("o2", "m1"));

        Ticket third = service.createTicket(paid("o3", "m1"));

        assertThat(third.getStatus()).isEqualTo(TicketStatus.REJECTED);
        assertThat(third.getRejectionReason()).contains("limit of 2");
        KitchenEvent event = (KitchenEvent) publisher.published.get(0).event();
        assertThat(event.orderId()).isEqualTo("o3");
        assertThat(event.reason()).contains("limit");
    }

    @Test
    @Tag("FR-21")
    @DisplayName("FR-21: READY tickets no longer count toward the limit")
    void finishedTicketsFreeCapacity() {
        Ticket t1 = service.createTicket(paid("o1", "m1"));
        service.createTicket(paid("o2", "m1"));
        service.execute(new StartPreparingCommand(t1.getTicketId(), tickets, publisher));
        service.execute(new MarkReadyCommand(t1.getTicketId(), tickets, publisher));

        assertThat(service.createTicket(paid("o3", "m1")).getStatus()).isEqualTo(TicketStatus.QUEUED);
    }

    @Test
    @Tag("FR-22")
    @DisplayName("FR-22: a cancel request for a QUEUED ticket is confirmed")
    void cancelQueued() {
        service.createTicket(paid("o1", "m1"));

        service.handleCancelRequest("o1");

        assertThat(tickets.findByOrderId("o1").orElseThrow().getStatus()).isEqualTo(TicketStatus.CANCELLED);
        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.KITCHEN_CANCEL_CONFIRMED);
    }

    @Test
    @Tag("FR-22")
    @DisplayName("FR-22: a cancel request after preparation started is refused and carries the ticket status")
    void cancelRefusedWhenPreparing() {
        Ticket t = service.createTicket(paid("o1", "m1"));
        service.execute(new StartPreparingCommand(t.getTicketId(), tickets, publisher));
        publisher.published.clear();

        service.handleCancelRequest("o1");

        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.KITCHEN_CANCEL_REFUSED);
        assertThat(((KitchenEvent) publisher.published.get(0).event()).ticketStatus()).isEqualTo("PREPARING");
        assertThat(tickets.findByOrderId("o1").orElseThrow().getStatus()).isEqualTo(TicketStatus.PREPARING);
    }

    @Test
    @Tag("FR-22")
    @Tag("NFR-5")
    @DisplayName("FR-22/NFR-5: a cancel request for a rejected or already cancelled ticket does nothing")
    void cancelIgnoredWhenAlreadyFinal() {
        unavailable.save(new UnavailableItem("m9"));
        service.createTicket(paid("o1", "m9"));
        service.createTicket(paid("o2", "m1"));
        service.handleCancelRequest("o2");
        publisher.published.clear();

        service.handleCancelRequest("o1");
        service.handleCancelRequest("o2");
        service.handleCancelRequest("unknown");

        assertThat(publisher.published).isEmpty();
    }

    @Test
    @Tag("FR-20")
    @DisplayName("FR-20: without a status filter, only active (QUEUED and PREPARING) tickets are listed")
    void listActive() {
        Ticket t1 = service.createTicket(paid("o1", "m1"));
        service.createTicket(paid("o2", "m1"));
        service.execute(new StartPreparingCommand(t1.getTicketId(), tickets, publisher));
        service.execute(new MarkReadyCommand(t1.getTicketId(), tickets, publisher));

        assertThat(service.listTickets(null)).extracting(Ticket::getOrderId).containsExactly("o2");
        assertThat(service.listTickets(TicketStatus.READY)).extracting(Ticket::getOrderId).containsExactly("o1");
    }
}
