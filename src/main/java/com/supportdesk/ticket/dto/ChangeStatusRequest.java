package com.supportdesk.ticket.dto;

import com.supportdesk.ticket.entity.TicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * note: required when resolving (resolution details) or reopening (reason); optional otherwise.
 * It is stored as a comment (internal for escalations, public otherwise).
 */
public record ChangeStatusRequest(

        @NotNull(message = "Status is required")
        TicketStatus status,

        @NotNull(message = "Ticket version is required")
        Long version,

        @Size(max = 2000, message = "Note must be at most 2000 characters")
        String note) {
}
