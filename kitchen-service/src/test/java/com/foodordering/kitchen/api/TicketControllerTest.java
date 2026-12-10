package com.foodordering.kitchen.api;

import com.foodordering.kitchen.command.MarkReadyCommand;
import com.foodordering.kitchen.command.RejectTicketCommand;
import com.foodordering.kitchen.command.StartPreparingCommand;
import com.foodordering.kitchen.domain.IllegalTicketTransitionException;
import com.foodordering.kitchen.domain.KitchenService;
import com.foodordering.kitchen.domain.Ticket;
import com.foodordering.kitchen.domain.TicketItem;
import com.foodordering.kitchen.domain.TicketRepository;
import com.foodordering.kitchen.domain.TicketStatus;
import com.foodordering.kitchen.messaging.EventPublisher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TicketController.class)
class TicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private KitchenService kitchenService;

    @MockitoBean
    private TicketRepository repository;

    @MockitoBean
    private EventPublisher publisher;

    private static Ticket ticket() {
        return new Ticket("o1", List.of(new TicketItem("m1", "Pie", 2)));
    }

    @Test
    @Tag("FR-20")
    @DisplayName("FR-20: GET /api/tickets?status=QUEUED lists tickets with that status")
    void listByStatus() throws Exception {
        when(kitchenService.listTickets(TicketStatus.QUEUED)).thenReturn(List.of(ticket()));

        mockMvc.perform(get("/api/tickets").param("status", "QUEUED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value("o1"))
                .andExpect(jsonPath("$[0].items[0].quantity").value(2));
    }

    @Test
    @Tag("FR-20")
    @DisplayName("Command pattern / FR-20: start, ready and reject each run their own command through KitchenService")
    void endpointsRunCommands() throws Exception {
        when(kitchenService.execute(any())).thenReturn(ticket());

        mockMvc.perform(post("/api/tickets/t1/start")).andExpect(status().isOk());
        mockMvc.perform(post("/api/tickets/t1/ready")).andExpect(status().isOk());
        mockMvc.perform(post("/api/tickets/t1/reject").contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"no fish\"}")).andExpect(status().isOk());

        verify(kitchenService).execute(isA(StartPreparingCommand.class));
        verify(kitchenService).execute(isA(MarkReadyCommand.class));
        verify(kitchenService).execute(isA(RejectTicketCommand.class));
    }

    @Test
    @DisplayName("A step that is not allowed returns 409")
    void illegalIs409() throws Exception {
        when(kitchenService.execute(any()))
                .thenThrow(new IllegalTicketTransitionException(TicketStatus.READY, "start"));

        mockMvc.perform(post("/api/tickets/t1/start")).andExpect(status().isConflict());
    }

    @Test
    @Tag("NFR-11")
    @DisplayName("NFR-11: an invalid status filter is rejected with 400")
    void badStatusIs400() throws Exception {
        mockMvc.perform(get("/api/tickets").param("status", "BOGUS")).andExpect(status().isBadRequest());
    }
}
