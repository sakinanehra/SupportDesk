package com.supportdesk.ticket.dto;

import com.supportdesk.ticket.entity.TicketPriority;
import com.supportdesk.ticket.entity.TicketStatus;

import java.time.Instant;

/** One row of the ticket table (no description, to keep lists light). */
public record TicketSummaryResponse(
        Long id,
        String ticketNumber,
        String subject,
        TicketStatus status,
        TicketPriority priority,
        String categoryName,
        String customerName,
        String assignedAgentName,
        Instant createdAt,
        Instant updatedAt) {
}
