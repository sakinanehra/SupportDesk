package com.supportdesk.ticket.dto;

import jakarta.validation.constraints.NotNull;

/** version = the ticket version the client last saw (optimistic locking). */
public record AssignTicketRequest(

        @NotNull(message = "Agent is required")
        Long agentId,

        @NotNull(message = "Ticket version is required")
        Long version) {
}
