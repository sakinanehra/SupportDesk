package com.supportdesk.ticket.dto;

import com.supportdesk.ticket.entity.TicketPriority;
import com.supportdesk.ticket.entity.TicketStatus;

import java.util.List;

/** Optional filters chosen by the user. They are always combined with the mandatory company and role scope. */
public record TicketFilter(
        List<TicketStatus> statuses,
        TicketPriority priority,
        Long categoryId,
        Long assignedAgentId,
        boolean unassigned,
        String text) {
}
