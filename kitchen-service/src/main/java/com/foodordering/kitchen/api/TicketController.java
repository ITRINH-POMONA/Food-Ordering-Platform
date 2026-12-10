package com.foodordering.kitchen.api;

import com.foodordering.kitchen.command.MarkReadyCommand;
import com.foodordering.kitchen.command.RejectTicketCommand;
import com.foodordering.kitchen.command.StartPreparingCommand;
import com.foodordering.kitchen.domain.KitchenService;
import com.foodordering.kitchen.domain.TicketRepository;
import com.foodordering.kitchen.domain.TicketStatus;
import com.foodordering.kitchen.messaging.EventPublisher;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Staff actions arrive here and become command objects (Command pattern). */
@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final KitchenService kitchenService;
    private final TicketRepository repository;
    private final EventPublisher publisher;

    public TicketController(KitchenService kitchenService, TicketRepository repository, EventPublisher publisher) {
        this.kitchenService = kitchenService;
        this.repository = repository;
        this.publisher = publisher;
    }

    @GetMapping
    @Operation(summary = "List tickets by status; without a status, lists active tickets (FR-20)")
    public List<TicketResponse> listTickets(@RequestParam(required = false) TicketStatus status) {
        return kitchenService.listTickets(status).stream().map(TicketResponse::from).toList();
    }

    @PostMapping("/{ticketId}/start")
    @Operation(summary = "Mark a ticket as preparing (FR-20)")
    public TicketResponse start(@PathVariable String ticketId) {
        return TicketResponse.from(kitchenService.execute(new StartPreparingCommand(ticketId, repository, publisher)));
    }

    @PostMapping("/{ticketId}/ready")
    @Operation(summary = "Mark a ticket as ready (FR-20)")
    public TicketResponse ready(@PathVariable String ticketId) {
        return TicketResponse.from(kitchenService.execute(new MarkReadyCommand(ticketId, repository, publisher)));
    }

    @PostMapping("/{ticketId}/reject")
    @Operation(summary = "Reject a queued ticket the kitchen can not make (FR-21)")
    public TicketResponse reject(@PathVariable String ticketId, @RequestBody(required = false) RejectRequest request) {
        String reason = request == null ? null : request.reason();
        return TicketResponse.from(kitchenService.execute(
                new RejectTicketCommand(ticketId, reason, repository, publisher)));
    }
}
