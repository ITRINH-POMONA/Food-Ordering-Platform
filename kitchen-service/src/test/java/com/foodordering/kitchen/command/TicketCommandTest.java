package com.foodordering.kitchen.command;

import com.foodordering.contracts.events.KitchenEvent;
import com.foodordering.contracts.messaging.Messaging.RoutingKeys;
import com.foodordering.kitchen.domain.IllegalTicketTransitionException;
import com.foodordering.kitchen.domain.Ticket;
import com.foodordering.kitchen.domain.TicketItem;
import com.foodordering.kitchen.domain.TicketNotFoundException;
import com.foodordering.kitchen.domain.TicketRepository;
import com.foodordering.kitchen.domain.TicketStatus;
import com.foodordering.kitchen.support.RecordingPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Command pattern: each command has its intended effect and publishes the change (FR-23). */
class TicketCommandTest {

    private final TicketRepository repository = mock(TicketRepository.class);
    private final RecordingPublisher publisher = new RecordingPublisher();
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        ticket = new Ticket("o1", List.of(new TicketItem("m1", "Pie", 1)));
        when(repository.findById(ticket.getTicketId())).thenReturn(Optional.of(ticket));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @Tag("FR-20")
    @Tag("FR-23")
    @DisplayName("FR-20/FR-23: StartPreparingCommand starts the ticket and publishes kitchen.preparing")
    void start() {
        Ticket t = new StartPreparingCommand(ticket.getTicketId(), repository, publisher).execute();

        assertThat(t.getStatus()).isEqualTo(TicketStatus.PREPARING);
        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.KITCHEN_PREPARING);
        assertThat(publisher.published.get(0).orderId()).isEqualTo("o1");
    }

    @Test
    @Tag("FR-20")
    @Tag("FR-23")
    @DisplayName("FR-20/FR-23: MarkReadyCommand finishes the ticket and publishes kitchen.ready")
    void ready() {
        ticket.start();
        new MarkReadyCommand(ticket.getTicketId(), repository, publisher).execute();

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.READY);
        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.KITCHEN_READY);
    }

    @Test
    @Tag("FR-21")
    @Tag("FR-23")
    @DisplayName("FR-21/FR-23: RejectTicketCommand rejects with the reason and publishes kitchen.rejected")
    void reject() {
        new RejectTicketCommand(ticket.getTicketId(), "Out of fish", repository, publisher).execute();

        KitchenEvent event = (KitchenEvent) publisher.published.get(0).event();
        assertThat(publisher.routingKeys()).containsExactly(RoutingKeys.KITCHEN_REJECTED);
        assertThat(event.reason()).isEqualTo("Out of fish");
        assertThat(event.ticketStatus()).isEqualTo("REJECTED");
    }

    @Test
    @Tag("FR-23")
    @DisplayName("FR-23: a command that is not allowed changes nothing and publishes nothing")
    void illegalCommandPublishesNothing() {
        assertThatThrownBy(() -> new MarkReadyCommand(ticket.getTicketId(), repository, publisher).execute())
                .isInstanceOf(IllegalTicketTransitionException.class);
        assertThat(publisher.published).isEmpty();
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("A command for an unknown ticket throws TicketNotFoundException")
    void unknownTicket() {
        assertThatThrownBy(() -> new StartPreparingCommand("nope", repository, publisher).execute())
                .isInstanceOf(TicketNotFoundException.class);
    }
}
