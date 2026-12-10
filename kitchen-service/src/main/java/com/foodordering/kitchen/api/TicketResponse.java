package com.foodordering.kitchen.api;

import com.foodordering.kitchen.domain.Ticket;
import com.foodordering.kitchen.domain.TicketStatus;

import java.time.Instant;
import java.util.List;

public record TicketResponse(String ticketId, String orderId, TicketStatus status, String rejectionReason,
                             Instant createdAt, Instant updatedAt, List<Item> items) {

    public record Item(String menuItemId, String name, int quantity) {
    }

    public static TicketResponse from(Ticket t) {
        return new TicketResponse(t.getTicketId(), t.getOrderId(), t.getStatus(), t.getRejectionReason(),
                t.getCreatedAt(), t.getUpdatedAt(),
                t.getItems().stream().map(i -> new Item(i.getMenuItemId(), i.getName(), i.getQuantity())).toList());
    }
}
