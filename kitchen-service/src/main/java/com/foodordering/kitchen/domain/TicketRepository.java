package com.foodordering.kitchen.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, String> {

    Optional<Ticket> findByOrderId(String orderId);

    List<Ticket> findByStatusInOrderByCreatedAt(Collection<TicketStatus> statuses);

    long countByStatusIn(Collection<TicketStatus> statuses);

    default long countActive() {
        return countByStatusIn(List.of(TicketStatus.QUEUED, TicketStatus.PREPARING));
    }
}
