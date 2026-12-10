package com.foodordering.kitchen.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketTest {

    private static Ticket ticket() {
        return new Ticket("o1", List.of(new TicketItem("m1", "Pie", 1)));
    }

    @Test
    @Tag("FR-20")
    @DisplayName("FR-20: a ticket goes QUEUED -> PREPARING -> READY")
    void happyPath() {
        Ticket t = ticket();
        assertThat(t.getStatus()).isEqualTo(TicketStatus.QUEUED);
        t.start();
        assertThat(t.getStatus()).isEqualTo(TicketStatus.PREPARING);
        t.markReady();
        assertThat(t.getStatus()).isEqualTo(TicketStatus.READY);
    }

    @Test
    @Tag("FR-20")
    @DisplayName("FR-20: a ticket can not be marked ready before preparing, or started twice")
    void illegalSteps() {
        Ticket t = ticket();
        assertThatThrownBy(t::markReady).isInstanceOf(IllegalTicketTransitionException.class);
        t.start();
        assertThatThrownBy(t::start).isInstanceOf(IllegalTicketTransitionException.class);
    }

    @Test
    @Tag("FR-21")
    @DisplayName("FR-21: only a queued ticket can be rejected, and the reason is kept")
    void reject() {
        Ticket t = ticket();
        t.reject("No fish today");
        assertThat(t.getStatus()).isEqualTo(TicketStatus.REJECTED);
        assertThat(t.getRejectionReason()).isEqualTo("No fish today");

        Ticket started = ticket();
        started.start();
        assertThatThrownBy(() -> started.reject("late")).isInstanceOf(IllegalTicketTransitionException.class);
    }

    @Test
    @Tag("FR-22")
    @DisplayName("FR-22: only a queued ticket can be cancelled")
    void cancel() {
        Ticket t = ticket();
        t.cancel();
        assertThat(t.getStatus()).isEqualTo(TicketStatus.CANCELLED);

        Ticket started = ticket();
        started.start();
        assertThatThrownBy(started::cancel).isInstanceOf(IllegalTicketTransitionException.class);
    }
}
